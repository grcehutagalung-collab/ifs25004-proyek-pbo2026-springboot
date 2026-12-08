package org.delcom.ifs25004springbootfreelanceflow.domain.exception;

public class EntityNotFoundException extends DomainException {
    public EntityNotFoundException(String entity, Object id) { super(entity + " dengan id " + id + " tidak ditemukan"); }
}
