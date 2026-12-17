package com.demo.wellness_center.adapter.security;

import com.demo.wellness_center.domain.models.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class WellnessUserDetails implements UserDetails {

    private final User user;

    public WellnessUserDetails(User user) {
        this.user = user;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
    }

    @Override public String getPassword() { return user.getPassword(); }

    // The user id, not the email: controllers and the activity log read the id from Authentication.getName().
    @Override public String getUsername() { return user.getId().toString(); }

    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }

    // Same check as before: the account must be active and approved.
    @Override
    public boolean isEnabled() {
        return Boolean.TRUE.equals(user.getActive()) && Boolean.TRUE.equals(user.getApproved());
    }

    public User getUser() { return user; }
}
