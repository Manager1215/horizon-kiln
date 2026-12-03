package kiln;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LocalVariableNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Kiln's stand-ins made to fit the mods' mixins before Mixin applies them (D-089). A stand-in repeats the game's
 * names and signatures, not all of them: where a mixin names a field or method of the game's class that Kiln's
 * stand-in hasn't got, Mixin would refuse the mixin ({@code @Shadow}, {@code @Accessor} and {@code @Invoker} must find
 * their member). Kiln adds the member first, as its generator would have (D-075): a field with its type's default (a
 * static logger with a logger, D-247), a
 * method that gives back its type's default and says once in Kiln's log that it was called (kiln.Missing). Only into
 * Kiln's own classes (from its runtime jar), never into a mod's, where a missing member is the mod's error.
 */
final class MixinStandIns {
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/";
    private static final String SHADOW = MIXIN + "Shadow;";
    private static final String ACCESSOR = MIXIN + "gen/Accessor;";
    private static final String INVOKER = MIXIN + "gen/Invoker;";
    private static final String OVERWRITE = MIXIN + "Overwrite;";
    private static final String INJECT = MIXIN + "injection/Inject;";
    private static final String RETURN_VALUE = "Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;";
    private static final String WRAP_METHOD = "Lcom/llamalad7/mixinextras/injector/wrapmethod/WrapMethod;";
    private static final String CALLBACK = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String RETURNABLE = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final String OPERATION = "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;";
    private static final String LOGGER = "Lorg/slf4j/Logger;";
    private static final String LOCAL = "Lcom/llamalad7/mixinextras/sugar/Local;";
    private static final String LOCAL_REF = "Lcom/llamalad7/mixinextras/sugar/ref/";
    /** The points of a method as a whole, where a method Kiln adds (with no code of the game's) is as good as any. */
    private static final java.util.Set<String> WHOLE = java.util.Set.of("HEAD", "RETURN", "TAIL");
    /** Mixin's pattern for an accessor's or invoker's name (its AccessorInfo.AccessorName). */
    private static final Pattern NAME = Pattern.compile("^(get|is|set|call|invoke|new|create)(([A-Z])(.*?))(_\\$md.*)?$");

    /** The access of the method {@link #inherited} last found (its caller reads it right after). */
    private static final ThreadLocal<Integer> INHERITED_ACCESS = ThreadLocal.withInitial(() -> 0);

    private MixinStandIns() {}

    /** Adds to {@code target} (a stand-in) what {@code mixins} name and it lacks; what was added, by name. */
    static List<String> fit(ClassNode target, List<? extends IMixinInfo> mixins) {
        OWNER.set(target.name);
        List<String> added = new ArrayList<>();
        // The methods the mixins bring themselves (merged into the class, an @Intrinsic one too): an injector into
        // one goes into the mixin's own, and one Kiln added before it would stop the merge (Player Animation
        // Library's AvatarMixin, its tick and @Inject into tick, D-355).
        java.util.Set<String> brought = new java.util.HashSet<>();
        for (IMixinInfo info : mixins) {
            ClassNode mixin;
            try {
                mixin = info.getClassNode(0);
            } catch (RuntimeException e) {
                continue;
            }
            if (mixin != null) {
                for (MethodNode m : mixin.methods) {
                    if (!m.name.startsWith("<") && merged(m)) {
                        brought.add(m.name);
                        brought.add(m.name + m.desc);
                    }
                }
            }
        }
        // The methods added for a whole-method injector: they get the locals its handlers capture (D-350).
        java.util.Set<MethodNode> made = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (IMixinInfo info : mixins) {
            ClassNode mixin;
            try {
                mixin = info.getClassNode(0);
            } catch (RuntimeException e) {
                continue;
            }
            if (mixin == null) {
                continue;
            }
            String who = MixinErrors.who(info);
            for (FieldNode f : mixin.fields) {
                AnnotationNode shadow = annotation(f.visibleAnnotations, f.invisibleAnnotations, SHADOW);
                if (shadow != null) {
                    String name = unprefixed(f.name, shadow);
                    if (field(target, name) == null && inherited(target.superName, name, null) == null) {
                        addField(target, name, f.desc, (f.access & Opcodes.ACC_STATIC) != 0, added, who);
                    }
                }
            }
            for (MethodNode m : mixin.methods) {
                AnnotationNode shadow = annotation(m.visibleAnnotations, m.invisibleAnnotations, SHADOW);
                AnnotationNode accessor = annotation(m.visibleAnnotations, m.invisibleAnnotations, ACCESSOR);
                AnnotationNode invoker = annotation(m.visibleAnnotations, m.invisibleAnnotations, INVOKER);
                boolean isStatic = (m.access & Opcodes.ACC_STATIC) != 0;
                AnnotationNode overwrite = annotation(m.visibleAnnotations, m.invisibleAnnotations, OVERWRITE);
                if (overwrite != null) {
                    // The game's method the mixin replaces: added, then Mixin puts the mod's code in it.
                    if (!m.name.startsWith("<") && method(target, m.name, m.desc) == null) {
                        addMethod(target, m.name, m.desc, m.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED
                                | Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC), added, who);
                    }
                    continue;
                }
                for (String[] wanted : injectedInto(m)) {
                    String name = wanted[0];
                    String desc = wanted[1];
                    if (desc == null ? hasNamed(target, name) : method(target, name, desc) != null) {
                        for (MethodNode had : target.methods) {
                            if (made.contains(had) && had.name.equals(name) && (desc == null || had.desc.equals(desc))) {
                                captured(had, m);
                            }
                        }
                        continue;
                    }
                    if (brought.contains(desc == null ? name : name + desc)) {
                        continue;
                    }
                    if (desc == null) {
                        desc = inferred(m);
                    }
                    // A @ModifyReturnValue handler may be static for an instance method: only the others say.
                    boolean returnValue = annotation(m.visibleAnnotations, m.invisibleAnnotations, RETURN_VALUE) != null;
                    if (desc != null) {
                        MethodNode adding = addMethod(target, name, desc, isStatic && !returnValue ? Opcodes.ACC_STATIC
                                : 0, added, who);
                        made.add(adding);
                        captured(adding, m);
                    }
                }
                if (shadow != null) {
                    String name = unprefixed(m.name, shadow);
                    if (!name.equals("<init>") && method(target, name, m.desc) == null) {
                        addMethod(target, name, m.desc, isStatic ? Opcodes.ACC_STATIC : 0, added, who);
                    }
                } else if (accessor != null) {
                    String name = named(accessor, m.name);
                    Type[] args = Type.getArgumentTypes(m.desc);
                    Type ret = Type.getReturnType(m.desc);
                    String desc = ret == Type.VOID_TYPE ? (args.length == 1 ? args[0].getDescriptor() : null)
                            : ret.getDescriptor();
                    if (name != null && desc != null && field(target, name) == null
                            && inherited(target.superName, name, null) == null) {
                        addField(target, name, desc, isStatic, added, who);
                    }
                } else if (invoker != null) {
                    String name = named(invoker, m.name);
                    // A constructor invoker names <init> or the target itself: making constructors is for the
                    // stand-in's author, as the generator's report says.
                    if (name != null && !name.equals("<init>") && !name.equals(target.name)
                            && !name.equals(target.name.replace('/', '.')) && !(isStatic
                            && Type.getReturnType(m.desc).getInternalName().equals(target.name)
                            && (m.name.startsWith("new") || m.name.startsWith("create")))
                            && method(target, name, m.desc) == null) {
                        addMethod(target, name, m.desc, isStatic ? Opcodes.ACC_STATIC : 0, added, who);
                    }
                }
            }
        }
        return added;
    }

    /**
     * The methods an injector that takes a method as a whole names ({@code @Inject} at HEAD, RETURN or TAIL,
     * MixinExtras' {@code @ModifyReturnValue} and {@code @WrapMethod}), as name and descriptor (null when its
     * selector gives none). One that hooks a point inside a method needs that method's code, which an added method
     * hasn't: none. Wildcards, patterns and constructors aren't for adding.
     */
    private static List<String[]> injectedInto(MethodNode m) {
        AnnotationNode a = annotation(m.visibleAnnotations, m.invisibleAnnotations, INJECT);
        if (a != null) {
            Object at = value(a, "at");
            List<?> ats = at instanceof List<?> l ? l : at == null ? List.of() : List.of(at);
            if (ats.isEmpty()) {
                return List.of();
            }
            for (Object o : ats) {
                Object point = o instanceof AnnotationNode n ? value(n, "value") : null;
                if (!(point instanceof String p) || !WHOLE.contains(p)) {
                    return List.of();
                }
            }
        } else {
            a = annotation(m.visibleAnnotations, m.invisibleAnnotations, RETURN_VALUE);
            if (a != null) {
                Object at = value(a, "at");
                List<?> ats = at instanceof List<?> l ? l : at == null ? List.of() : List.of(at);
                for (Object o : ats) {
                    Object point = o instanceof AnnotationNode n ? value(n, "value") : null;
                    if (!(point instanceof String p) || !WHOLE.contains(p)) {
                        return List.of();
                    }
                }
            } else {
                a = annotation(m.visibleAnnotations, m.invisibleAnnotations, WRAP_METHOD);
            }
        }
        if (a == null) {
            return List.of();
        }
        Object methods = value(a, "method");
        List<?> selectors = methods instanceof List<?> l ? l : methods == null ? List.of() : List.of(methods);
        List<String[]> found = new ArrayList<>();
        for (Object o : selectors) {
            if (!(o instanceof String s) || s.isEmpty() || s.startsWith("/") || s.contains("*")) {
                continue;
            }
            if (s.startsWith("L") && s.indexOf(';') > 0) {
                s = s.substring(s.indexOf(';') + 1);
            }
            String name = s.contains("(") ? s.substring(0, s.indexOf('(')) : s;
            String desc = s.contains("(") ? s.substring(s.indexOf('(')) : null;
            if (name.isEmpty() || name.startsWith("<") || (desc != null && !desc.matches("\\(.*\\).+"))) {
                continue;
            }
            found.add(new String[] {name, desc});
        }
        return found;
    }

    /**
     * A handler's target's descriptor, when its selector gives only a name: an {@code @Inject}'s arguments before its
     * callback, and what its {@code CallbackInfoReturnable} holds (the generic's type, a primitive for a boxed one);
     * a {@code @ModifyReturnValue}'s value and the arguments after it; a {@code @WrapMethod}'s arguments before its
     * operation, and what it returns.
     */
    private static String inferred(MethodNode m) {
        Type[] args = Type.getArgumentTypes(m.desc);
        StringBuilder params = new StringBuilder("(");
        if (annotation(m.visibleAnnotations, m.invisibleAnnotations, INJECT) != null) {
            for (Type arg : args) {
                if (arg.getDescriptor().equals(CALLBACK)) {
                    return params.append(")V").toString();
                }
                if (arg.getDescriptor().equals(RETURNABLE)) {
                    return params.append(")").append(returned(m.signature)).toString();
                }
                params.append(arg.getDescriptor());
            }
            return null;
        }
        if (annotation(m.visibleAnnotations, m.invisibleAnnotations, RETURN_VALUE) != null) {
            if (args.length == 0) {
                return null;
            }
            for (int i = 1; i < args.length; i++) {
                params.append(args[i].getDescriptor());
            }
            return params.append(")").append(args[0].getDescriptor()).toString();
        }
        for (Type arg : args) {
            if (arg.getDescriptor().equals(OPERATION)) {
                return params.append(")").append(Type.getReturnType(m.desc).getDescriptor()).toString();
            }
            params.append(arg.getDescriptor());
        }
        return null;
    }

    /** What a handler's {@code CallbackInfoReturnable<T>} holds, from its generic signature: T, unboxed. */
    private static String returned(String signature) {
        String marker = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable<";
        int at = signature == null ? -1 : signature.indexOf(marker);
        if (at < 0) {
            return "Ljava/lang/Object;";
        }
        int start = at + marker.length();
        int depth = 0;
        StringBuilder type = new StringBuilder();
        for (int i = start; i < signature.length(); i++) {
            char c = signature.charAt(i);
            if (c == '<') {
                depth++;
            } else if (c == '>') {
                if (depth == 0) {
                    break;
                }
                depth--;
            } else if (depth == 0) {
                type.append(c);
            }
        }
        String t = type.toString();
        if (t.startsWith("T") || t.startsWith("*") || t.startsWith("+") || t.startsWith("-")) {
            return "Ljava/lang/Object;";
        }
        return switch (t) {
            case "Ljava/lang/Boolean;" -> "Z";
            case "Ljava/lang/Integer;" -> "I";
            case "Ljava/lang/Long;" -> "J";
            case "Ljava/lang/Float;" -> "F";
            case "Ljava/lang/Double;" -> "D";
            case "Ljava/lang/Short;" -> "S";
            case "Ljava/lang/Byte;" -> "B";
            case "Ljava/lang/Character;" -> "C";
            default -> t;
        };
    }

    private static boolean hasNamed(ClassNode c, String name) {
        for (MethodNode m : c.methods) {
            if (m.name.equals(name)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether a mixin's method is merged into its target as it is: no injector, shadow, accessor, invoker or
     * overwrite on it (an {@code @Intrinsic} or {@code @Unique} one is), and not a handler (its annotations would say).
     */
    private static boolean merged(MethodNode m) {
        for (List<AnnotationNode> list : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (list == null) {
                continue;
            }
            for (AnnotationNode a : list) {
                if (a.desc.contains("/injection/") || a.desc.startsWith("Lcom/llamalad7/mixinextras/")
                        || a.desc.equals(SHADOW) || a.desc.equals(ACCESSOR) || a.desc.equals(INVOKER)
                        || a.desc.equals(OVERWRITE)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The member an accessor or invoker names: its value (a name or a selector), else its own name's. */
    private static String named(AnnotationNode a, String method) {
        Object value = value(a, "value");
        if (value instanceof String s && !s.isEmpty()) {
            if (s.startsWith("L") && s.indexOf(';') > 0) {
                s = s.substring(s.indexOf(';') + 1);
            }
            int stop = s.length();
            for (char c : new char[] {'(', ':'}) {
                if (s.indexOf(c) >= 0) {
                    stop = Math.min(stop, s.indexOf(c));
                }
            }
            return s.substring(0, stop);
        }
        Matcher m = NAME.matcher(method);
        if (!m.matches()) {
            return null;
        }
        String rest = m.group(2);
        return rest.equals(rest.toUpperCase(java.util.Locale.ROOT)) ? rest
                : Character.toLowerCase(rest.charAt(0)) + rest.substring(1);
    }

    /** A {@code @Shadow}'s name without its prefix ({@code shadow$} unless the annotation names another). */
    private static String unprefixed(String name, AnnotationNode shadow) {
        Object prefix = value(shadow, "prefix");
        String p = prefix instanceof String s ? s : "shadow$";
        return name.startsWith(p) ? name.substring(p.length()) : name;
    }

    private static void addField(ClassNode target, String name, String desc, boolean isStatic, List<String> added,
            String who) {
        boolean isInterface = (target.access & Opcodes.ACC_INTERFACE) != 0;
        if (isInterface && !isStatic) {
            return; // an interface has no instance fields: a class file with one would not load at all
        }
        // An interface's fields are public, static and final, or the JVM refuses the class (ClassFormatError).
        target.fields.add(new FieldNode(isInterface ? Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL
                : Opcodes.ACC_PROTECTED | (isStatic ? Opcodes.ACC_STATIC : 0), name, desc, null, null));
        // A static logger (the game's classes' LOGGER) gets one, first thing as the class initializes, as the game's
        // has: a mixin's code uses it as it is, and a bound reference to it ({@code LOGGER::info}) throws on null.
        if (isStatic && LOGGER.equals(desc) && (target.access & Opcodes.ACC_INTERFACE) == 0) {
            InsnList init = new InsnList();
            init.add(new LdcInsnNode(Type.getObjectType(target.name)));
            init.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "org/slf4j/LoggerFactory", "getLogger",
                    "(Ljava/lang/Class;)" + LOGGER, false));
            init.add(new FieldInsnNode(Opcodes.PUTSTATIC, target.name, name, desc));
            MethodNode clinit = method(target, "<clinit>", "()V");
            if (clinit == null) {
                clinit = new MethodNode(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
                init.add(new InsnNode(Opcodes.RETURN));
                clinit.instructions.add(init);
                target.methods.add(clinit);
            } else {
                clinit.instructions.insert(init);
            }
            clinit.maxStack = Math.max(clinit.maxStack, 1);
            added.add(name + " (a field with a logger, for " + who + ")");
            return;
        }
        added.add(name + " (a field, for " + who + ")");
    }

    /**
     * An interface's methods are public or private, never protected or package-private: a class file with another
     * refuses to load (ClassFormatError "illegal modifiers"), as Registry and WeatheringCopper did for Polymer and
     * Filament's shadows of their protected-looking methods. Such a method becomes public.
     */
    private static MethodNode interfaceSafe(ClassNode target, MethodNode m) {
        if ((target.access & Opcodes.ACC_INTERFACE) != 0 && (m.access & Opcodes.ACC_PRIVATE) == 0) {
            m.access = (m.access & ~Opcodes.ACC_PROTECTED) | Opcodes.ACC_PUBLIC;
        }
        return m;
    }

    /**
     * The locals an {@code @Inject} handler captures with MixinExtras' {@code @Local} (its arguments after the
     * callback, not {@code argsOnly}), given to a method Kiln added for it (D-350): the game's method has them, and a
     * handler that captures one finds none in a method without code (Litematica's {@code cameraState} at the tail of
     * {@code GameRenderer.extractCamera}, MaLiLib's {@code ProfilerFiller} in {@code LevelRenderer.render}). Each is
     * its type's default, stored first thing, named in the method's local variable table as the handler names it
     * (by type alone when it names none); Mixin reads the locals from that table.
     */
    private static void captured(MethodNode target, MethodNode handler) {
        if (annotation(handler.visibleAnnotations, handler.invisibleAnnotations, INJECT) == null) {
            return;
        }
        Type[] args = Type.getArgumentTypes(handler.desc);
        int callback = -1;
        for (int i = 0; i < args.length; i++) {
            if (args[i].getDescriptor().equals(CALLBACK) || args[i].getDescriptor().equals(RETURNABLE)) {
                callback = i;
                break;
            }
        }
        if (callback < 0) {
            return;
        }
        for (int i = callback + 1; i < args.length; i++) {
            AnnotationNode local = annotation(parameter(handler.visibleParameterAnnotations, i),
                    parameter(handler.invisibleParameterAnnotations, i), LOCAL);
            String desc = args[i].getDescriptor();
            if (local == null || Boolean.TRUE.equals(value(local, "argsOnly")) || desc.startsWith(LOCAL_REF)) {
                continue;
            }
            Object names = value(local, "name");
            String name = names instanceof List<?> l && !l.isEmpty() ? String.valueOf(l.get(0))
                    : names instanceof String n && !n.isEmpty() ? n : null;
            addLocal(target, name, desc);
        }
    }

    private static List<AnnotationNode> parameter(List<AnnotationNode>[] annotations, int i) {
        return annotations == null || i >= annotations.length ? null : annotations[i];
    }

    /** A local of the method's (see {@link #captured}), unless it has one by that name (or of that type, unnamed). */
    private static void addLocal(MethodNode m, String name, String desc) {
        int arguments = (Type.getArgumentsAndReturnSizes(m.desc) >> 2) - ((m.access & Opcodes.ACC_STATIC) != 0 ? 1 : 0);
        if (m.localVariables == null) {
            m.localVariables = new ArrayList<>();
        }
        LabelNode begin;
        LabelNode live;
        LabelNode end;
        if (m.localVariables.isEmpty()) {
            // The table starts with the arguments, as the compiler's: this, then p0, p1... (Kiln's stand-ins' names).
            begin = new LabelNode();
            live = new LabelNode();
            end = new LabelNode();
            m.instructions.insert(live);
            m.instructions.insert(begin);
            m.instructions.add(end);
            int slot = 0;
            if ((m.access & Opcodes.ACC_STATIC) == 0) {
                m.localVariables.add(new LocalVariableNode("this", "L" + OWNER.get() + ";", null, begin, end, slot++));
            }
            Type[] params = Type.getArgumentTypes(m.desc);
            for (int i = 0; i < params.length; i++) {
                m.localVariables.add(new LocalVariableNode("p" + i, params[i].getDescriptor(), null, begin, end, slot));
                slot += params[i].getSize();
            }
        } else {
            begin = m.localVariables.get(0).start;
            end = m.localVariables.get(0).end;
            live = null;
            for (LocalVariableNode v : m.localVariables) {
                if (v.index >= arguments) {
                    live = v.start;
                }
            }
            if (live == null) {
                live = new LabelNode();
                m.instructions.insert(begin, live);
            }
        }
        for (LocalVariableNode v : m.localVariables) {
            if (v.index >= arguments && (name != null ? v.name.equals(name) : v.desc.equals(desc))) {
                return;
            }
        }
        Type type = Type.getType(desc);
        int slot = m.maxLocals;
        m.maxLocals += type.getSize();
        InsnList store = new InsnList();
        store.add(new InsnNode(switch (type.getSort()) {
            case Type.BOOLEAN, Type.CHAR, Type.BYTE, Type.SHORT, Type.INT -> Opcodes.ICONST_0;
            case Type.LONG -> Opcodes.LCONST_0;
            case Type.FLOAT -> Opcodes.FCONST_0;
            case Type.DOUBLE -> Opcodes.DCONST_0;
            default -> Opcodes.ACONST_NULL;
        }));
        store.add(new VarInsnNode(type.getOpcode(Opcodes.ISTORE), slot));
        m.instructions.insertBefore(live, store);
        m.localVariables.add(new LocalVariableNode(name != null ? name : "local" + slot, desc, null, live, end, slot));
    }

    /** The class {@link #fit} is fitting, for the {@code this} of a local variable table it makes. */
    private static final ThreadLocal<String> OWNER = new ThreadLocal<>();

    /** A method added: {@code access} its static flag and, when it has one, its visibility (protected otherwise). */
    private static MethodNode addMethod(ClassNode target, String name, String desc, int access, List<String> added,
            String who) {
        boolean isStatic = (access & Opcodes.ACC_STATIC) != 0;
        int visibility = access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED | Opcodes.ACC_PRIVATE);
        MethodNode m = new MethodNode((visibility == 0 ? Opcodes.ACC_PROTECTED : visibility)
                | (isStatic ? Opcodes.ACC_STATIC : 0), name, desc, null, null);
        // Its sizes, as a compiler would give them: Mixin puts its own locals (a callback) after the arguments.
        m.maxLocals = Type.getArgumentsAndReturnSizes(desc) >> 2;
        if (isStatic) {
            m.maxLocals--;
        }
        m.maxStack = Math.max(m.maxLocals, 2) + 1;
        InsnList code = m.instructions;
        // Declared by a class the stand-in extends (where the game declares it in the class itself): the method calls
        // that one, so the stand-in's code stays what it was.
        String owner = inherited(target.superName, name, desc);
        if (owner != null) {
            // It overrides that one: never less visible, or other classes' calls to it fail (IllegalAccessError) where
            // they reached the inherited one before (D-101).
            int inheritedAccess = INHERITED_ACCESS.get();
            if ((inheritedAccess & Opcodes.ACC_PUBLIC) != 0) {
                m.access = (m.access & ~(Opcodes.ACC_PROTECTED | Opcodes.ACC_PRIVATE)) | Opcodes.ACC_PUBLIC;
            } else if ((inheritedAccess & Opcodes.ACC_PROTECTED) != 0 && (m.access & Opcodes.ACC_PUBLIC) == 0) {
                m.access = (m.access & ~Opcodes.ACC_PRIVATE) | Opcodes.ACC_PROTECTED;
            }
            int slot = 0;
            if (!isStatic) {
                code.add(new VarInsnNode(Opcodes.ALOAD, 0));
                slot = 1;
            }
            for (Type arg : Type.getArgumentTypes(desc)) {
                code.add(new VarInsnNode(arg.getOpcode(Opcodes.ILOAD), slot));
                slot += arg.getSize();
            }
            code.add(new MethodInsnNode(isStatic ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, owner, name, desc,
                    false));
            code.add(new InsnNode(Type.getReturnType(desc).getOpcode(Opcodes.IRETURN)));
            target.methods.add(interfaceSafe(target, m));
            added.add(name + desc + " (calling " + owner.replace('/', '.') + "'s, for " + who + ")");
            return m;
        }
        code.add(new LdcInsnNode(target.name.replace('/', '.') + "." + name));
        code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "kiln/Missing", "called", "(Ljava/lang/String;)V", false));
        Type ret = Type.getReturnType(desc);
        switch (ret.getSort()) {
            case Type.VOID -> code.add(new InsnNode(Opcodes.RETURN));
            case Type.BOOLEAN, Type.CHAR, Type.BYTE, Type.SHORT, Type.INT -> {
                code.add(new InsnNode(Opcodes.ICONST_0));
                code.add(new InsnNode(Opcodes.IRETURN));
            }
            case Type.LONG -> {
                code.add(new InsnNode(Opcodes.LCONST_0));
                code.add(new InsnNode(Opcodes.LRETURN));
            }
            case Type.FLOAT -> {
                code.add(new InsnNode(Opcodes.FCONST_0));
                code.add(new InsnNode(Opcodes.FRETURN));
            }
            case Type.DOUBLE -> {
                code.add(new InsnNode(Opcodes.DCONST_0));
                code.add(new InsnNode(Opcodes.DRETURN));
            }
            default -> {
                code.add(new InsnNode(Opcodes.ACONST_NULL));
                code.add(new InsnNode(Opcodes.ARETURN));
            }
        }
        target.methods.add(interfaceSafe(target, m));
        added.add(name + desc + " (a method, for " + who + ")");
        return m;
    }

    /**
     * The class above {@code start} (itself or one it extends) that declares the member, not private: a method by name
     * and descriptor, a field ({@code desc} null) by name; null when none does. Read from the class files, nothing
     * loaded.
     */
    private static String inherited(String start, String name, String desc) {
        for (String c = start; c != null && !c.equals("java/lang/Object"); ) {
            ClassNode node = new ClassNode();
            try {
                new org.objectweb.asm.ClassReader(MixinService.bytes(c)).accept(node,
                        org.objectweb.asm.ClassReader.SKIP_CODE);
            } catch (Exception e) {
                return null;
            }
            if (desc == null) {
                FieldNode f = field(node, name);
                if (f != null) {
                    return (f.access & Opcodes.ACC_PRIVATE) == 0 ? c : null;
                }
            } else {
                MethodNode m = method(node, name, desc);
                if (m != null) {
                    INHERITED_ACCESS.set(m.access);
                    return (m.access & (Opcodes.ACC_PRIVATE | Opcodes.ACC_ABSTRACT)) == 0 ? c : null;
                }
            }
            c = node.superName;
        }
        return null;
    }

    private static FieldNode field(ClassNode c, String name) {
        for (FieldNode f : c.fields) {
            if (f.name.equals(name)) {
                return f;
            }
        }
        return null;
    }

    private static MethodNode method(ClassNode c, String name, String desc) {
        for (MethodNode m : c.methods) {
            if (m.name.equals(name) && m.desc.equals(desc)) {
                return m;
            }
        }
        return null;
    }

    static AnnotationNode annotation(List<AnnotationNode> visible, List<AnnotationNode> invisible, String desc) {
        for (List<AnnotationNode> list : java.util.Arrays.asList(visible, invisible)) {
            if (list != null) {
                for (AnnotationNode a : list) {
                    if (a.desc.equals(desc)) {
                        return a;
                    }
                }
            }
        }
        return null;
    }

    static Object value(AnnotationNode a, String key) {
        if (a != null && a.values != null) {
            for (int i = 0; i + 1 < a.values.size(); i += 2) {
                if (a.values.get(i).equals(key)) {
                    return a.values.get(i + 1);
                }
            }
        }
        return null;
    }
}
