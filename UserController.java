package com.example.springbootcrud.controller;

import com.example.springbootcrud.entity.User;
import com.example.springbootcrud.repository.UserRepository;
import jakarta.servlet.ServletContext;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

@Controller
public class UserController {

    private static final Logger logger = LoggerFactory.getLogger(UserController.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ServletContext servletContext;

    @GetMapping("/")
    public String listUsers(Model model) {
        model.addAttribute("users", userRepository.findAll());
        return "list"; // This is your list.html page
    }

    @GetMapping("/user/new")
    public String showCreateForm(Model model) {
        model.addAttribute("user", new User());
        return "form"; // This is your form.html page
    }

    @PostMapping("/user/save")
    public String saveUser(@Valid @ModelAttribute("user") User user,
            BindingResult result,
            @RequestParam("file") MultipartFile file,
            RedirectAttributes redirectAttributes) {

        // If there are validation errors, log them and return the user to the form page
        if (result.hasErrors()) {
            logger.error("Validation errors: {}", result.getAllErrors());
            return "form"; // Return to the form if validation fails
        }

        // Prepare the upload directory
        String uploadDir = servletContext.getRealPath("/uploads/");
        File uploadFolder = new File(uploadDir);
        if (!uploadFolder.exists()) {
            uploadFolder.mkdirs(); // Create the uploads folder if it doesn't exist
        }

        // Handle image upload if a file is provided
        if (!file.isEmpty()) {
            try {
                String fileName = StringUtils.cleanPath(file.getOriginalFilename());
                logger.info("Uploading file: {}", fileName);

                // Copy the file to the destination directory
                Path destination = Path.of(uploadDir, fileName);
                Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);

                // Store the file name in the database
                user.setProfileImage(fileName);
                logger.info("Profile image saved: {}", fileName);

            } catch (IOException e) {
                logger.error("Error uploading file: ", e);
                result.rejectValue("profileImage", "error.user", "Could not upload image.");
                return "form"; // Return to the form if upload fails
            }
        }

        // Save the user object to the database
        userRepository.save(user);
        redirectAttributes.addFlashAttribute("message", "User saved successfully!");
        return "redirect:/"; // Redirect to the list of users
    }

    @GetMapping("/user/edit/{id}")
    public String editUser(@PathVariable Long id, Model model) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invalid user Id: " + id));
        model.addAttribute("user", user);
        return "form"; // This is your form.html page
    }

    @GetMapping("/user/delete/{id}")
    public String deleteUser(@PathVariable Long id) {
        userRepository.deleteById(id);
        return "redirect:/"; // Redirect to the list of users
    }

    @GetMapping("/user/image/{id}")
    @ResponseBody
    public byte[] getUserImage(@PathVariable Long id) throws IOException {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invalid user Id: " + id));

        String fileName = user.getProfileImage();
        if (fileName != null && !fileName.isBlank()) {
            File imageFile = new File(servletContext.getRealPath("/uploads/") + fileName);
            if (imageFile.exists()) {
                return Files.readAllBytes(imageFile.toPath());
            }
        }

        return new byte[0]; // Return empty if image is not found
    }
}
