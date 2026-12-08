package org.delcom.ifs25004springbootfreelanceflow.adapter.repository;

import org.delcom.ifs25004springbootfreelanceflow.domain.entity.Identifiable;
import org.delcom.ifs25004springbootfreelanceflow.domain.repository.IRepository;
import java.util.*;

/** Repository di memori untuk unit test use case (terbaru di atas, seperti versi JDBC). */
public class InMemoryRepository<T extends Identifiable<T>> implements IRepository<T, Integer> {
    private final Map<Integer, T> store = new LinkedHashMap<>();
    private int sequence = 0;

    @Override public T save(T entity) {
        T saved = entity.id() == null ? entity.withId(++sequence) : entity;
        store.put(saved.id(), saved);
        return saved;
    }

    @Override public Optional<T> findById(Integer id) { return Optional.ofNullable(store.get(id)); }

    @Override public List<T> findAll() {
        List<T> list = new ArrayList<>(store.values());
        Collections.reverse(list);
        return list;
    }

    @Override public void deleteById(Integer id) { store.remove(id); }
}
