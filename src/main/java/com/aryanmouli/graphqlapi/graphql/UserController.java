package com.aryanmouli.graphqlapi.graphql;

import com.aryanmouli.graphqlapi.graphql.Dtos.StatsDto;
import com.aryanmouli.graphqlapi.graphql.Dtos.UserDto;
import com.aryanmouli.graphqlapi.graphql.Inputs.CreateUserInput;
import com.aryanmouli.graphqlapi.service.StatsService;
import com.aryanmouli.graphqlapi.service.UserService;
import jakarta.validation.Valid;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Controller
@Validated
public class UserController {

    private final UserService users;
    private final StatsService stats;

    public UserController(UserService users, StatsService stats) {
        this.users = users;
        this.stats = stats;
    }

    @QueryMapping
    public List<UserDto> users() {
        return users.list().stream().map(UserDto::from).toList();
    }

    @QueryMapping
    public UserDto user(@Argument Long id) {
        return UserDto.from(users.get(id));
    }

    @QueryMapping
    public StatsDto stats() {
        return stats.stats();
    }

    @MutationMapping
    public UserDto createUser(@Argument @Valid CreateUserInput input) {
        return UserDto.from(users.create(input));
    }
}
