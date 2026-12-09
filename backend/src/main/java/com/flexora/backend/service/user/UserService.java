package com.flexora.backend.service.user;

import com.flexora.backend.entity.User;

import java.util.List;

public interface UserService {

    public long countAllUsers();

    public User findById(int id);

    public List<User> findByUsername(String username);

    public User findByEmail(String email);

    public User findByToken(String token);

    public User save(User user);

    public void deleteById(int id);

    public List<User> findAll();

}
