package com.oauth.security.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ContactController {

    @Autowired
    UserDetailsService userDetailsService;

    @GetMapping("/contact")
    public String saveContactInquiryDetails() {
        return "Save Contact details";
    }
}
