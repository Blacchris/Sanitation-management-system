package com.sanitation.management;

import java.security.SecureRandom;

public class Main {



    public static void main(String[] args) {


        SecureRandom secureRandom = new SecureRandom();
        byte[] nonce = new byte[12];

        secureRandom.nextBytes(nonce);

        for (byte i : nonce) {
            System.out.printf("%s, ", i);
        }

    }
}
