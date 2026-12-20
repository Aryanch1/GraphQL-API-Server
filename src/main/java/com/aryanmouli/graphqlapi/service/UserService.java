package com.aryanmouli.graphqlapi.service;

import com.aryanmouli.graphqlapi.graphql.Inputs.CreateUserInput;
import com.aryanmouli.graphqlapi.model.AppUser;
import com.aryanmouli.graphqlapi.repository.AppUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class UserService {

    private final AppUserRepository users;

    public UserService(AppUserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<AppUser> list() {
        return users.findAll();
    }

    @Transactional(readOnly = true)
    public AppUser get(Long id) {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    public AppUser create(CreateUserInput input) {
        String email = input.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new BusinessRuleException("A user with email " + email + " already exists");
        }
        return users.save(new AppUser(input.name().trim(), email));
    }
}
