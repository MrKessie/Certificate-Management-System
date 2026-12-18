package com.cms.Controller;

import com.cms.Model.User;
import com.cms.Repository.UserRepository;
import com.cms.Service.AccountService;
import com.cms.Service.UserActivityService;
import com.cms.Service.UserService;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
//import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/certificate-management-system/user")
public class UserController {

    @Autowired
    UserService userService;

    @Autowired
    AccountService accountService;

    @Autowired
    UserRepository userRepository;

    @Autowired
    UserActivityService userActivityService;

    private User currentUser() {
        return userService.findById(Integer.parseInt(SecurityContextHolder.getContext().getAuthentication().getName()));
    }

    /** Sets a temporary password (the user must change it at next sign-in) and unlocks the account. */
    @PostMapping("/reset-password/{userId}")
    public ResponseEntity<Map<String, String>> resetPassword(@PathVariable int userId, @RequestParam String temporaryPassword) {
        User user = userService.findById(userId);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "User not found."));
        }
        String problem = accountService.setTemporaryPassword(user, temporaryPassword);
        if (problem != null) {
            return ResponseEntity.badRequest().body(Map.of("message", problem));
        }
        userActivityService.logActivity(currentUser(), "RESET_USER_PASSWORD", "Set a temporary password for user " + userId);
        return ResponseEntity.ok(Map.of("message", "Temporary password set. The user must change it when they next sign in."));
    }

    @PostMapping("/unlock/{userId}")
    public ResponseEntity<Map<String, String>> unlock(@PathVariable int userId) {
        User user = userService.findById(userId);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "User not found."));
        }
        user.setLockedUntil(null);
        user.setFailedLoginAttempts(0);
        userRepository.save(user);
        userActivityService.logActivity(currentUser(), "UNLOCK_USER", "Unlocked user " + userId);
        return ResponseEntity.ok(Map.of("message", "The account is unlocked."));
    }

    /** For a user who lost their phone: they can sign in with their password alone and set it up again. */
    @PostMapping("/disable-2fa/{userId}")
    public ResponseEntity<Map<String, String>> disableTwoFactor(@PathVariable int userId) {
        User user = userService.findById(userId);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "User not found."));
        }
        user.setTotpSecret(null);
        user.setTotpLastStep(null);
        userRepository.save(user);
        userActivityService.logActivity(currentUser(), "DISABLE_USER_2FA", "Turned off two-factor sign-in for user " + userId);
        return ResponseEntity.ok(Map.of("message", "Two-factor sign-in is off for this user."));
    }



    @GetMapping("/all")
    @ResponseBody
    public List<User> usersList() {
        return userService.usersList();
    }

    @DeleteMapping("/delete/{userId}")
    public ResponseEntity<String> deleteUser(@PathVariable int userId) {
        if (userService.userExistByUserId(userId)) {
            userService.deleteUser(userId);
            return ResponseEntity.ok("User deleted successfully!");
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found.");
        }
    }



}
