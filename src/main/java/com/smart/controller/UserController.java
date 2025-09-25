package com.smart.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.Principal;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.smart.dao.ContactRepository;
import com.smart.dao.UserRepository;
import com.smart.entities.Contact;
import com.smart.entities.User;

@Controller
@RequestMapping("/user")
public class UserController {

    private static final Logger logger = LoggerFactory.getLogger(UserController.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ContactRepository contactRepository;

    @Value("${upload.directory:Uploads/}")
    private String uploadDirectory;

    // 🔹 Common user data available in model for all requests
    @ModelAttribute
    public void addCommonData(Model model, Principal principal) {
        String userName = principal.getName();
        User user = userRepository.getUserByUserName(userName);
        model.addAttribute("user", user);
    }

    // 🔹 Dashboard
    @GetMapping("/index")
    public String dashboard(Model model) {
        model.addAttribute("title", "User Dashboard");
        return "normal/user_dashboard";
    }

    // 🔹 Open add contact form
    @GetMapping("/add-contact")
    public String openAddContactForm(Model model) {
        model.addAttribute("title", "Add Contact");
        model.addAttribute("contact", new Contact());
        return "normal/add_contact_form";
    }

    // 🔹 Process contact form (Add new contact)
    @PostMapping("/process-contact")
    public String processContact(@ModelAttribute Contact contact,
                                 @RequestParam("profileImage") MultipartFile file,
                                 Principal principal, Model model) {
        try {
            String imageName;

            if (!file.isEmpty()) {
                String originalFileName = file.getOriginalFilename();
                String fileExtension = (originalFileName != null && originalFileName.contains("."))
                        ? originalFileName.substring(originalFileName.lastIndexOf("."))
                        : ".png";
                imageName = UUID.randomUUID().toString() + fileExtension;

                Path uploadPath = Paths.get(uploadDirectory).toAbsolutePath();
                if (!Files.exists(uploadPath)) {
                    Files.createDirectories(uploadPath);
                }

                Path filePath = uploadPath.resolve(imageName);
                Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

                logger.info("File saved: {}", filePath);
            } else {
                imageName = "default.png";
            }

            contact.setImage(imageName);

            String userName = principal.getName();
            User user = userRepository.getUserByUserName(userName);

            contact.setUser(user);
            user.getContacts().add(contact);

            userRepository.save(user);

            model.addAttribute("message", "Contact saved successfully!");
        } catch (IOException e) {
            logger.error("File upload failed", e);
            model.addAttribute("message", "File upload failed: " + e.getMessage());
        }

        return "normal/add_contact_form";
    }

    // 🔹 Open edit contact form
    @GetMapping("/contact/edit/{id}")
    public String openEditContactForm(@PathVariable("id") Integer id, Model model, Principal principal) {
        try {
            Optional<Contact> optionalContact = contactRepository.findById(id);

            if (optionalContact.isPresent()) {
                Contact contact = optionalContact.get();
                String userName = principal.getName();
                User user = userRepository.getUserByUserName(userName);

                if (contact.getUser().getId() == user.getId()) {
                    model.addAttribute("title", "Edit Contact");
                    model.addAttribute("contact", contact);
                    model.addAttribute("editMode", true);
                    return "normal/edit_contact_form";
                } else {
                    return "redirect:/user/show-contacts/0?error=You can only edit your own contacts";
                }
            } else {
                return "redirect:/user/show-contacts/0?error=Contact not found";
            }
        } catch (Exception e) {
            return "redirect:/user/show-contacts/0?error=Error loading contact";
        }
    }

    // 🔹 Process edit contact form
    @PostMapping("/contact/update/{id}")
    public String processUpdateContact(@PathVariable("id") Integer id,
                                       @ModelAttribute Contact contact,
                                       @RequestParam("profileImage") MultipartFile file,
                                       Principal principal) {
        try {
            Optional<Contact> optionalContact = contactRepository.findById(id);

            if (optionalContact.isPresent()) {
                Contact existingContact = optionalContact.get();
                String userName = principal.getName();
                User user = userRepository.getUserByUserName(userName);

                if (existingContact.getUser().getId() != user.getId()) {
                    return "redirect:/user/show-contacts/0?error=You can only edit your own contacts";
                }

                // Update fields
                existingContact.setName(contact.getName());
                existingContact.setSecondName(contact.getSecondName());
                existingContact.setPhone(contact.getPhone());
                existingContact.setEmail(contact.getEmail());
                existingContact.setWork(contact.getWork());
                existingContact.setDescription(contact.getDescription());

                // Handle image
                if (!file.isEmpty()) {
                    if (existingContact.getImage() != null && !"default.png".equals(existingContact.getImage())) {
                        Path oldImagePath = Paths.get(uploadDirectory).toAbsolutePath().resolve(existingContact.getImage());
                        if (Files.exists(oldImagePath)) {
                            Files.delete(oldImagePath);
                        }
                    }

                    String originalFileName = file.getOriginalFilename();
                    String fileExtension = (originalFileName != null && originalFileName.contains("."))
                            ? originalFileName.substring(originalFileName.lastIndexOf("."))
                            : ".png";
                    String newImageName = UUID.randomUUID().toString() + fileExtension;

                    Path uploadPath = Paths.get(uploadDirectory).toAbsolutePath();
                    if (!Files.exists(uploadPath)) {
                        Files.createDirectories(uploadPath);
                    }

                    Path newFilePath = uploadPath.resolve(newImageName);
                    Files.copy(file.getInputStream(), newFilePath, StandardCopyOption.REPLACE_EXISTING);

                    existingContact.setImage(newImageName);
                }

                contactRepository.save(existingContact);

                return "redirect:/user/show-contacts/0?success=Contact updated successfully";
            } else {
                return "redirect:/user/show-contacts/0?error=Contact not found";
            }
        } catch (Exception e) {
            return "redirect:/user/show-contacts/0?error=Failed to update contact";
        }
    }

    // 🔹 Delete contact handler
    @PostMapping("/contact/delete/{id}")
    public String deleteContact(@PathVariable("id") Integer id, Principal principal) {
        try {
            String userName = principal.getName();
            User user = userRepository.getUserByUserName(userName);

            Contact contact = contactRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Contact not found"));

            if (contact.getUser().getId() != user.getId()) {
                return "redirect:/user/show-contacts/0?error=You can only delete your own contacts";
            }

            if (contact.getImage() != null && !"default.png".equals(contact.getImage())) {
                Path imagePath = Paths.get(uploadDirectory).toAbsolutePath().resolve(contact.getImage());
                if (Files.exists(imagePath)) {
                    Files.delete(imagePath);
                }
            }

            contactRepository.delete(contact);

            return "redirect:/user/show-contacts/0?success=Contact deleted successfully";
        } catch (Exception e) {
            return "redirect:/user/show-contacts/0?error=Failed to delete contact";
        }
    }

    // 🔹 Redirect non-paginated to paginated
    @GetMapping("/show_contacts")
    public String showAllContactsRedirect() {
        return "redirect:/user/show-contacts/0";
    }

    // 🔹 Show contacts with pagination
    @GetMapping("/show-contacts/{page}")
    public String showContactsPaginated(@PathVariable("page") int page,
                                        Model model,
                                        Principal principal,
                                        @RequestParam(value = "success", required = false) String successMessage,
                                        @RequestParam(value = "error", required = false) String errorMessage) {
        try {
            String userName = principal.getName();
            User user = userRepository.getUserByUserName(userName);

            Pageable pageable = PageRequest.of(Math.max(page, 0), 5);
            Page<Contact> contactsPage = contactRepository.findContactsByUser(user.getId(), pageable);

            model.addAttribute("title", "Show Contacts");
            model.addAttribute("contacts", contactsPage.getContent());
            model.addAttribute("currentPage", contactsPage.getNumber());
            model.addAttribute("totalPages", contactsPage.getTotalPages());
            model.addAttribute("totalElements", contactsPage.getTotalElements());

            // ✅ Safe pagination flags
            model.addAttribute("hasPrevious", contactsPage.hasPrevious());
            model.addAttribute("hasNext", contactsPage.hasNext());

            if (successMessage != null) model.addAttribute("message", successMessage);
            if (errorMessage != null) model.addAttribute("error", errorMessage);

        } catch (Exception e) {
            model.addAttribute("contacts", Collections.emptyList());
            model.addAttribute("error", "Error loading contacts");
        }

        return "normal/show_contacts";
    }

    // 🔹 Default redirect
    @GetMapping("/show-contacts")
    public String showContactsDefault() {
        return "redirect:/user/show-contacts/0";
    }
    
    // Your Profile Handler
    @GetMapping("/profile")
    public String yourProfile(Model model) {
    	
    	model.addAttribute("title", "Profile Page");
    	return "normal/profile";
    }
}
