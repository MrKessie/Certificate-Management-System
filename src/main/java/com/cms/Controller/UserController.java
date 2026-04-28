package com.cms.Controller;

import com.cms.Enum.*;
import com.cms.Model.User;
import com.cms.Service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/certificate-management-system/user")
public class UserController {

    @Autowired
    UserService userService;

    @GetMapping("/all")
    @ResponseBody
    // Handles users List.
    public List<User> usersList() {
        return userService.usersList();
    }

    @DeleteMapping("/delete/{userId}")
    // Deletes User.
    public ResponseEntity<String> deleteUser(@PathVariable int userId) {
        if (userService.userExistByUserId(userId)) {
            userService.deleteUser(userId);
            return ResponseEntity.ok("User deleted successfully!");
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found.");
        }
    }

}
