package com.example.libraryhtn;

import com.example.libraryhtn.support.PostgresTestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@Import(PostgresTestcontainersConfiguration.class)
@TestPropertySource(properties = "spring.docker.compose.enabled=false")
class LibraryhtnApplicationTests {

    @Test
    void contextLoads() {
    }

}
