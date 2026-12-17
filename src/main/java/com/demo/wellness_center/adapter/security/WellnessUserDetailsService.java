package com.demo.wellness_center.adapter.security;

import com.demo.wellness_center.domain.port.UserPort;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WellnessUserDetailsService implements UserDetailsService {

    private final UserPort userPort;

    /** The username is the user id (the JWT subject), see WellnessUserDetails.getUsername(). */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return userPort.findById(UUID.fromString(username))
                .map(WellnessUserDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }
}