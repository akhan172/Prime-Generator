package com.prime.generator.api.exception;

import lombok.Getter;

@Getter
public class ServerBusyException extends RuntimeException{
    private final int retryAfter;

    public ServerBusyException(int retryAfterSeconds) {
        super("Server is currently at maximum prime computation capacity. Please retry later.");
        this.retryAfter = retryAfterSeconds;
    }
}
