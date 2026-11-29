package com.devoxx.devoxxdemo1.karate;

import com.intuit.karate.junit5.Karate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PaymentStatusKarateIT {

    @LocalServerPort
    int port;

    @Karate.Test
    Karate paymentsFunctionalSuite() {
        System.setProperty("karate.server.port", String.valueOf(port));
        return Karate.run("classpath:karate/payments");
    }
}
