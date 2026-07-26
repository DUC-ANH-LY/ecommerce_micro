package com.ecommerce.customer_service.application.command.dtos;

public record CreateCustomerCommand(
    String id, String username, String email, String firstName, String lastName) {}
