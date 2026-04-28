package com.cms.Service;

import com.cms.Model.User;
import com.cms.Repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class LoginService {

    @Autowired
    UserRepository userRepository;
    // Finds User.
    public User findUser(int userId) {
        return userRepository.findById(userId);
    }

    // Updates User.
    public void updateUser(User user) {
        userRepository.save(user);
    }

    // Finds User.
    public User findUser(int userId, String password) {
        return userRepository.findUserByUserIdAndPassword(userId, password);
    }
}
