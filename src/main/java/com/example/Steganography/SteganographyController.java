package com.example.Steganography;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

@Controller // Tells Spring this class handles web URL routing
public class SteganographyController {

    @Autowired // Automatically connects the Service we wrote earlier
    private SteganographyService stegoService;

    // This displays the main page when you go to http://localhost:8080
    @GetMapping("/")
    public String index() {
        return "index"; // Looks for a file named index.html in templates folder
    }

    // Handles the "Encode" button click
    @PostMapping("/encode")
    public ResponseEntity<byte[]> encode(@RequestParam("image") MultipartFile file,
                                         @RequestParam("message") String message) throws Exception {

        if (message == null || message.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter a secret message to hide.");
        }

        // Use the service to hide the message in the image
        byte[] stegoImage = stegoService.encode(file.getInputStream(), message.trim());

        // Send the new image back to the user's browser as a downloadable file
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"secret_image.png\"")
                .contentType(MediaType.IMAGE_PNG)
                .body(stegoImage);
    }

    // Handles the "Decode" button click
    @PostMapping("/decode")
    public String decode(@RequestParam("image") MultipartFile file, Model model) throws Exception {

        // Use the service to extract the hidden message
        String decodedMessage = stegoService.decode(file.getInputStream());

        // Pass the hidden message back to the webpage to be displayed
        model.addAttribute("decodedMessage", decodedMessage);
        return "index"; // Reloads the page with the message visible
    }

    // Friendly error handling: shows the message in the UI instead of a raw 500 page
    @ExceptionHandler(Exception.class)
    public String handleError(Exception e, Model model) {
        String msg = e.getMessage();
        if (msg == null || msg.trim().isEmpty()) {
            msg = "Something went wrong. Please try again with a valid PNG image.";
        }
        model.addAttribute("error", msg);
        return "index";
    }
}
