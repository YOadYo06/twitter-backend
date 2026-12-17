package com.youness.twitter.common;

import org.springframework.security.oauth2.jwt.Jwt;

public final class CurrentUser {

    private CurrentUser() {}

    /** The "sub" claim of our token is the user id. */
    public static long id(Jwt jwt) {
        return Long.parseLong(jwt.getSubject());
    }
}