package org.delcom.ifs25004springbootfreelanceflow;

import org.junit.jupiter.api.Test;

class AppTest {
    @Test void mainStartsApplicationContext() {
        App.main(new String[]{
                "--spring.main.web-application-type=none",
                "--spring.datasource.url=jdbc:h2:mem:apptest;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                "--spring.datasource.username=sa",
                "--spring.datasource.password=",
                "--ROOT_PASSWORD=rootpass1"});
    }
}
