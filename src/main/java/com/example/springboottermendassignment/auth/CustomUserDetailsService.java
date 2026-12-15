package com.example.springboottermendassignment.auth;

import com.example.springboottermendassignment.entity.User;
import com.example.springboottermendassignment.repository.UserRepository;
import com.example.springboottermendassignment.security.CustomUserDetails;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {
    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String mail) throws UsernameNotFoundException {
        User user = userRepository.selectUserByMail(mail);
        if (user == null) {
            throw new UsernameNotFoundException("メールアドレスまたはパスワードが違います");
        }
        return new CustomUserDetails(user);
    }
}
