package com.swa.workalloc;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// UserDetailsServiceAutoConfiguration is excluded because we use our own JWT login,
// not Spring's default generated-password user.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class WorkAllocApplication {

    static {
        // Some JVMs (notably on Windows) resolve the local timezone to the old alias
        // "Asia/Calcutta" instead of the current IANA name "Asia/Kolkata". The Postgres
        // JDBC driver sends that name to the server as a session parameter, and some
        // Postgres builds reject the old alias outright ("invalid value for parameter
        // TimeZone"). Forcing the JVM default here, before anything else runs (including
        // the JDBC driver), avoids that. Same offset (UTC+05:30) either way.
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
    }

    public static void main(String[] args) {
        SpringApplication.run(WorkAllocApplication.class, args);
    }
}
