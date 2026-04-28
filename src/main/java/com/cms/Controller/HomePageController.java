package com.cms.Controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping(value = "/homepage")
public class HomePageController {

    @GetMapping
    // Handles show Home Page.
    public String showHomePage() {
        return "dashboard-page";
    }
}
