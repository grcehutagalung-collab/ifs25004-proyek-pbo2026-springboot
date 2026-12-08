package org.delcom.ifs25004springbootfreelanceflow;

import java.nio.file.Path;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class App {
    public static void main(String[] args) {
        DotEnv.load(Path.of(".env"));
        SpringApplication.run(App.class, args);
    }
}
