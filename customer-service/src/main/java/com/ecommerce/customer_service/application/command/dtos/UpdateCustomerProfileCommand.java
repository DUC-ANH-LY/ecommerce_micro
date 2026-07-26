package com.ecommerce.customer_service.application.command.dtos;

public record UpdateCustomerProfileCommand(
    String usernameOrId, String firstName, String lastName, String phoneNumber, String address) {}
