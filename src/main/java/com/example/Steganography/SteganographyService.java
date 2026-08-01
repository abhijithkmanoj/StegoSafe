package com.example.Steganography;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

import javax.imageio.ImageIO;

import org.springframework.stereotype.Service;

@Service // Marks class for Spring Dependency Injection
public class SteganographyService {

    public byte[] encode(InputStream imageStream, String message) throws Exception {
        // Decodes the input stream into a manipulatable image object
        BufferedImage originalImage = ImageIO.read(imageStream); 
        if (originalImage == null) throw new Exception("Invalid image file");

        // TYPE_INT_RGB: Ensures a standard 24-bit color format (8 bits per R, G, B)
        BufferedImage image = new BufferedImage(originalImage.getWidth(), originalImage.getHeight(), BufferedImage.TYPE_INT_RGB);
        
        // Graphics2D: The engine used to "draw" or copy pixel data
        Graphics2D g = image.createGraphics();
        g.drawImage(originalImage, 0, 0, null);
        g.dispose(); // Releases system memory resources used by the graphics engine

        String secret = message + "\0"; // Appends Null Terminator as a "stop sign" for the decoder
        byte[] msgBytes = secret.getBytes(); // Converts String text into a numeric byte array
        int msgIdx = 0;
        int bitIdx = 0;

        for (int y = 0; y < image.getHeight() && msgIdx < msgBytes.length; y++) {
            for (int x = 0; x < image.getWidth() && msgIdx < msgBytes.length; x++) {
                int rgb = image.getRGB(x, y); // Gets the 32-bit integer color of a pixel
                int blue = rgb & 0xFF; // Bitwise AND: Isolates the last 8 bits (Blue channel)
                
                // >> & 1: Shifts specific bit to the end and extracts it
                int bit = (msgBytes[msgIdx] >> (7 - bitIdx)) & 1;  //message bytes shifting H,a,i
                
                // & 0xFE | bit: Clears the last bit and plugs in the secret bit
                blue = (blue & 0xFE) | bit; 
                
                // & 0xFFFFFF00 | blue: Keeps R & G channels but updates the Blue channel
                int newRgb = (rgb & 0xFFFFFF00) | blue;   //OR blue
                image.setRGB(x, y, newRgb); // Updates the pixel in the image memory

                bitIdx++;
                if (bitIdx == 8) {
                    bitIdx = 0;
                    msgIdx++;
                }
            }
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream(); // Temporary memory buffer
        ImageIO.write(image, "png", baos); // Encodes the BufferedImage into PNG format
        return baos.toByteArray(); // Returns the raw byte data to the controller
    }

    public String decode(InputStream imageStream) throws Exception {
        BufferedImage originalImage = ImageIO.read(imageStream);
        if (originalImage == null) throw new Exception("Invalid image file");

        BufferedImage image = new BufferedImage(originalImage.getWidth(), originalImage.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.drawImage(originalImage, 0, 0, null);
        g.dispose();

        StringBuilder result = new StringBuilder(); // Efficiently builds the final string
        byte currentByte = 0;
        int bitIdx = 0;

        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int rgb = image.getRGB(x, y);
                int blue = rgb & 0xFF;
                int bit = blue & 1; // Extracts the hidden Least Significant Bit (LSB)
                
                // << 1 | bit: Shifts existing bits left and adds the new bit at the end
                currentByte = (byte) ((currentByte << 1) | bit); 
                bitIdx++;

                if (bitIdx == 8) {
                    if (currentByte == 0) return result.toString(); // Stops at the Null Terminator
                    
                    // (char) (byte & 0xFF): Converts the 8-bit number back into a text character
                    result.append((char) (currentByte & 0xFF)); 
                    currentByte = 0;
                    bitIdx = 0;
                }
            }
        }
        return result.toString();
    }
}