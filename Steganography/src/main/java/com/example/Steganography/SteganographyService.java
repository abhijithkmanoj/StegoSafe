package com.example.Steganography;

import org.springframework.stereotype.Service;
import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

@Service
public class SteganographyService {

    public byte[] encode(InputStream imageStream, String message) throws Exception {
        BufferedImage originalImage = ImageIO.read(imageStream);
        if (originalImage == null) throw new Exception("Invalid image file");

        // FIX: Create a NEW blank image that is definitely WRITABLE (TYPE_INT_RGB)
        BufferedImage image = new BufferedImage(originalImage.getWidth(), originalImage.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.drawImage(originalImage, 0, 0, null);
        g.dispose();

        String secret = message + "\0";
        byte[] msgBytes = secret.getBytes();
        int msgIdx = 0;
        int bitIdx = 0;

        for (int y = 0; y < image.getHeight() && msgIdx < msgBytes.length; y++) {
            for (int x = 0; x < image.getWidth() && msgIdx < msgBytes.length; x++) {
                int rgb = image.getRGB(x, y);
                int blue = rgb & 0xFF;
                int bit = (msgBytes[msgIdx] >> (7 - bitIdx)) & 1;
                blue = (blue & 0xFE) | bit;
                int newRgb = (rgb & 0xFFFFFF00) | blue;
                image.setRGB(x, y, newRgb);

                bitIdx++;
                if (bitIdx == 8) {
                    bitIdx = 0;
                    msgIdx++;
                }
            }
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "png", baos);
        return baos.toByteArray();
    }

    public String decode(InputStream imageStream) throws Exception {
        BufferedImage originalImage = ImageIO.read(imageStream);
        if (originalImage == null) throw new Exception("Invalid image file");

        // FIX: Ensure we are reading from a standard RGB format
        BufferedImage image = new BufferedImage(originalImage.getWidth(), originalImage.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.drawImage(originalImage, 0, 0, null);
        g.dispose();

        StringBuilder result = new StringBuilder();
        byte currentByte = 0;
        int bitIdx = 0;

        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int rgb = image.getRGB(x, y);
                int blue = rgb & 0xFF;
                int bit = blue & 1;
                currentByte = (byte) ((currentByte << 1) | bit);
                bitIdx++;

                if (bitIdx == 8) {
                    if (currentByte == 0) return result.toString();
                    result.append((char) (currentByte & 0xFF));
                    currentByte = 0;
                    bitIdx = 0;
                }
            }
        }
        return result.toString();
    }
}