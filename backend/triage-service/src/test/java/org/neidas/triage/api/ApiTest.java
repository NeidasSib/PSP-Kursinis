package org.neidas.triage.api;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Full application with the in-memory database and the sample data from the Flyway migrations. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(properties = "security.jwt.secret=" + ApiTest.JWT_SECRET)
@AutoConfigureMockMvc
public @interface ApiTest {

    String JWT_SECRET = "test-only-secret-test-only-secret-0123456789";
}
