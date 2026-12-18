package com.cms.Configurations;

import com.cms.Enum.Genders;
import com.cms.Enum.Roles;
import com.cms.Model.User;
import com.cms.Service.AccountService;
import com.cms.Service.PasswordPolicy;
import com.cms.Service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    @Autowired
    UserService userService;

    @Autowired
    AccountService accountService;






    @PostMapping("/register/user")
    public ResponseEntity<String> addUser(@RequestParam int userId, @RequestParam String fullName, @RequestParam String username,
                                          @RequestParam Genders gender, @RequestParam Roles role, @RequestParam String password,
                                          @RequestParam(required = false) String email) {
        String problem = PasswordPolicy.problem(password);
        if (problem != null) {
            return ResponseEntity.badRequest().body(problem);
        }
        if (userService.userExistByUserId(userId)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("User already exists.");
        }

        User user = userService.addUser(userId, fullName, username, gender, role, password);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("An error occurred.");
        }
        if (email != null && !email.isBlank()) {
            String emailProblem = accountService.setEmail(user, email);
            if (emailProblem != null) {
                return ResponseEntity.ok("User added, but the email was not saved: " + emailProblem);
            }
        }

        return ResponseEntity.ok("User added successfully!");
    }
}
