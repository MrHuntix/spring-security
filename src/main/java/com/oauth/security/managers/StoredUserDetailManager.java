package com.oauth.security.managers;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.UserDetailsManager;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class StoredUserDetailManager implements UserDetailsManager {

    @Autowired
    PasswordEncoder passwordEncoder;


    Map<String, UserDetails> userDB = new HashMap<>();

    @PostConstruct
    public void initUsers() {
        UserDetails user = User
                .withUsername("user")
                .password(passwordEncoder.encode("{scrypt}user"))
                .authorities("read")
                .build();

        UserDetails user2 = User
                .withUsername("user2")
                .password(passwordEncoder.encode("user"))
                .authorities("read")
                .build();

        UserDetails admin = User
                .withUsername("admin")
                .password(passwordEncoder.encode("admin"))
                .authorities("admin")
                .build();

        userDB.put(user.getUsername(), user);
        userDB.put(user2.getUsername(), user2);
        userDB.put(admin.getUsername(), admin);
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        if(username == null || username.isBlank() || username.isEmpty() || !userDB.containsKey(username)) {
            throw new UsernameNotFoundException("unable to load user");
        }
        return userDB.get(username);
    }

    @Override
    public void createUser(UserDetails user) {
        if(user==null) {
            return;
        }
        userDB.put(user.getUsername(), User
                .withUserDetails(user)
                .password(passwordEncoder.encode(user.getPassword()))
                .build());
    }

    @Override
    public void updateUser(UserDetails user) {
        if(user==null) {
            return;
        }
        userDB.replace(user.getUsername(), user);
    }

    @Override
    public void deleteUser(String username) {
        if(username==null) {
            return;
        }
        userDB.remove(username);
    }

    @Override
    public void changePassword(String oldPassword, String newPassword) {

    }

    @Override
    public boolean userExists(String username) {
        if(username==null) {
            return false;
        }
        return userDB.containsKey(username);
    }
}
