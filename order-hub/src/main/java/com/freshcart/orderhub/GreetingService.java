package com.freshcart.orderhub;

import org.apache.camel.Header;
import org.springframework.stereotype.Component;

@Component
public class GreetingService {

    public String greet(String body, @Header("customer") String customer) {
        return body + ", " + customer;
    }
}
