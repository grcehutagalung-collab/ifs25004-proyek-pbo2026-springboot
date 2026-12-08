package org.delcom.ifs25004springbootfreelanceflow.usecase;

import org.delcom.ifs25004springbootfreelanceflow.domain.Validator;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.Role;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.User;
import org.delcom.ifs25004springbootfreelanceflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25004springbootfreelanceflow.domain.exception.ValidationException;
import org.delcom.ifs25004springbootfreelanceflow.domain.repository.IPasswordHasher;
import org.delcom.ifs25004springbootfreelanceflow.domain.repository.IUserRepository;
import java.util.List;

public class AuthUseCase {
    public static final int MIN_PASSWORD = 8;
    private final IUserRepository users;
    private final IPasswordHasher hasher;

    public AuthUseCase(IUserRepository users, IPasswordHasher hasher) {
        this.users = users;
        this.hasher = hasher;
    }

    public User register(String username, String fullName, String password) {
        return create(username, fullName, password, Role.USER);
    }

    public void seedRoot(String username, String fullName, String password) {
        if (users.findByUsername(username).isEmpty()) create(username, fullName, password, Role.ADMIN);
    }

    private User create(String username, String fullName, String password, Role role) {
        String u = Validator.notBlank(username, "Username");
        String n = Validator.notBlank(fullName, "Nama lengkap");
        checkPassword(password);
        if (users.findByUsername(u).isPresent()) throw new ValidationException("Username sudah dipakai");
        return users.save(new User(null, u, hasher.hash(password), n, role, null));
    }

    public User login(String username, String password) {
        Validator.notBlank(username, "Username");
        Validator.notBlank(password, "Password");
        return users.findByUsername(username.trim())
                .filter(u -> hasher.matches(password, u.passwordHash()))
                .orElseThrow(() -> new ValidationException("Username atau password salah"));
    }

    public User updateProfile(Integer userId, String fullName, String newPassword, String photoPath) {
        User current = users.findById(userId).orElseThrow(() -> new EntityNotFoundException("User", userId));
        String name = Validator.notBlank(fullName, "Nama lengkap");
        String hash = current.passwordHash();
        if (newPassword != null && !newPassword.isBlank()) {
            checkPassword(newPassword);
            hash = hasher.hash(newPassword);
        }
        String photo = photoPath == null ? current.photoPath() : photoPath;
        return users.save(new User(current.id(), current.username(), hash, name, current.role(), photo));
    }

    public List<User> listUsers() {
        return users.findAll();
    }

    private void checkPassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD)
            throw new ValidationException("Password minimal " + MIN_PASSWORD + " karakter");
    }
}
