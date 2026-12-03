package net.minecraft.util;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Kiln's stand-in for {@code ArrayListDeque}: a list that is also a deque, the chat's sent messages
 * ({@code ChatComponent.recentChat}, D-307). Backed by an {@link ArrayList}; {@link #reversed} is a copy.
 */
public class ArrayListDeque<T> extends AbstractList<T> implements ListAndDeque<T> {
    private final ArrayList<T> items;

    public ArrayListDeque() {
        this(1);
    }

    public ArrayListDeque(int capacity) {
        items = new ArrayList<>(Math.max(0, capacity));
    }

    @Override
    public int size() {
        return items.size();
    }

    @Override
    public T get(int index) {
        return items.get(index);
    }

    @Override
    public T set(int index, T value) {
        return items.set(index, value);
    }

    @Override
    public void add(int index, T value) {
        items.add(index, value);
        modCount++;
    }

    @Override
    public T remove(int index) {
        modCount++;
        return items.remove(index);
    }

    @Override
    public void addFirst(T value) {
        add(0, value);
    }

    @Override
    public void addLast(T value) {
        add(size(), value);
    }

    @Override
    public boolean offerFirst(T value) {
        addFirst(value);
        return true;
    }

    @Override
    public boolean offerLast(T value) {
        addLast(value);
        return true;
    }

    @Override
    public T removeFirst() {
        if (isEmpty()) {
            throw new NoSuchElementException();
        }
        return remove(0);
    }

    @Override
    public T removeLast() {
        if (isEmpty()) {
            throw new NoSuchElementException();
        }
        return remove(size() - 1);
    }

    @Override
    public ListAndDeque<T> reversed() {
        ArrayListDeque<T> copy = new ArrayListDeque<>(size());
        for (int i = size() - 1; i >= 0; i--) {
            copy.addLast(get(i));
        }
        return copy;
    }

    @Override
    public T pollFirst() {
        return isEmpty() ? null : removeFirst();
    }

    @Override
    public T pollLast() {
        return isEmpty() ? null : removeLast();
    }

    @Override
    public T getFirst() {
        if (isEmpty()) {
            throw new NoSuchElementException();
        }
        return get(0);
    }

    @Override
    public T getLast() {
        if (isEmpty()) {
            throw new NoSuchElementException();
        }
        return get(size() - 1);
    }

    @Override
    public T peekFirst() {
        return isEmpty() ? null : get(0);
    }

    @Override
    public T peekLast() {
        return isEmpty() ? null : get(size() - 1);
    }

    @Override
    public boolean removeFirstOccurrence(Object value) {
        int at = indexOf(value);
        if (at < 0) {
            return false;
        }
        remove(at);
        return true;
    }

    @Override
    public boolean removeLastOccurrence(Object value) {
        int at = lastIndexOf(value);
        if (at < 0) {
            return false;
        }
        remove(at);
        return true;
    }

    @Override
    public Iterator<T> descendingIterator() {
        return reversed().iterator();
    }

    @Override
    public boolean offer(T value) {
        return offerLast(value);
    }

    @Override
    public T remove() {
        return removeFirst();
    }

    @Override
    public T poll() {
        return pollFirst();
    }

    @Override
    public T element() {
        return getFirst();
    }

    @Override
    public T peek() {
        return peekFirst();
    }

    @Override
    public void push(T value) {
        addFirst(value);
    }

    @Override
    public T pop() {
        return removeFirst();
    }
}
