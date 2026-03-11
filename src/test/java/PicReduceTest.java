import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PicReduceTest {

    @TempDir
    Path tempDir;

    private File testImageFile;
    private File largeTestImageFile;

    @BeforeEach
    void setUp() throws IOException {
        testImageFile = createTestImage(tempDir.resolve("test.jpg").toFile(), 100, 100);
        largeTestImageFile = createTestImage(tempDir.resolve("large_test.jpg").toFile(), 2000, 1500);
    }

    @AfterEach
    void tearDown() {
        deleteIfExists(testImageFile);
        deleteIfExists(largeTestImageFile);
    }

    private File createTestImage(File file, int width, int height) throws IOException {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        image.createGraphics().drawRect(0, 0, width - 1, height - 1);
        ImageIO.write(image, "jpg", file);
        return file;
    }

    private void deleteIfExists(File file) {
        if (file != null && file.exists()) {
            file.delete();
        }
    }

    @Test
    void testZipImageFile_Success() {
        String outputPath = tempDir.resolve("test_compressed.jpg").toString();

        String result = PicReduce.zipImageFile(
                testImageFile.getAbsolutePath(),
                50,
                50,
                0.8f,
                "_compressed"
        );

        assertNotNull(result);
        assertTrue(result.contains("_compressed"));
        File compressedFile = new File(result);
        assertTrue(compressedFile.exists());

        try {
            BufferedImage compressedImage = ImageIO.read(compressedFile);
            assertEquals(50, compressedImage.getWidth());
            assertEquals(50, compressedImage.getHeight());
        } catch (IOException e) {
            fail("Failed to read compressed image: " + e.getMessage());
        }

        compressedFile.delete();
    }

    @Test
    void testZipImageFile_NullInput() {
        String result = PicReduce.zipImageFile(null, 100, 100, 0.8f, "_test");
        assertNull(result);
    }

    @Test
    void testZipImageFile_NonExistentFile() {
        String result = PicReduce.zipImageFile(
                tempDir.resolve("non_existent.jpg").toString(),
                100,
                100,
                0.8f,
                "_test"
        );
        assertNull(result);
    }

    @Test
    void testZipImageFile_DifferentQuality() {
        String outputPath1 = tempDir.resolve("test_quality_1.jpg").toString();
        String outputPath2 = tempDir.resolve("test_quality_2.jpg").toString();

        String result1 = PicReduce.zipImageFile(
                testImageFile.getAbsolutePath(),
                80,
                80,
                0.3f,
                "_low"
        );

        String result2 = PicReduce.zipImageFile(
                testImageFile.getAbsolutePath(),
                80,
                80,
                1.0f,
                "_high"
        );

        assertNotNull(result1);
        assertNotNull(result2);

        File lowQualityFile = new File(result1);
        File highQualityFile = new File(result2);

        assertTrue(lowQualityFile.exists());
        assertTrue(highQualityFile.exists());

        lowQualityFile.delete();
        highQualityFile.delete();
    }

    @Test
    void testSaveMinPhoto_Success() throws Exception {
        String outputPath = tempDir.resolve("output_min.jpg").toString();

        PicReduce.saveMinPhoto(
                largeTestImageFile.getAbsolutePath(),
                outputPath,
                800,
                1
        );

        File outputFile = new File(outputPath);
        assertTrue(outputFile.exists());

        BufferedImage outputImage = ImageIO.read(outputFile);
        assertTrue(outputImage.getWidth() <= 800 || outputImage.getHeight() <= 800);

        outputFile.delete();
    }

    @Test
    void testSaveMinPhoto_ScaleGreaterThanOne() throws Exception {
        String outputPath = tempDir.resolve("output_scale.jpg").toString();

        PicReduce.saveMinPhoto(
                largeTestImageFile.getAbsolutePath(),
                outputPath,
                500,
                2
        );

        File outputFile = new File(outputPath);
        assertTrue(outputFile.exists());

        BufferedImage outputImage = ImageIO.read(outputFile);
        assertTrue(outputImage.getWidth() <= 1000 || outputImage.getHeight() <= 1000);

        outputFile.delete();
    }

    @Test
    void testSaveMinPhoto_ImageSmallerThanBase() throws Exception {
        String outputPath = tempDir.resolve("output_small.jpg").toString();

        PicReduce.saveMinPhoto(
                testImageFile.getAbsolutePath(),
                outputPath,
                200,
                1
        );

        File outputFile = new File(outputPath);
        assertTrue(outputFile.exists());

        BufferedImage outputImage = ImageIO.read(outputFile);
        assertEquals(100, outputImage.getWidth());
        assertEquals(100, outputImage.getHeight());

        outputFile.delete();
    }

    @Test
    void testSaveMinPhoto_NonExistentSource() {
        String outputPath = tempDir.resolve("output_error.jpg").toString();

        assertThrows(Exception.class, () -> {
            PicReduce.saveMinPhoto(
                    tempDir.resolve("non_existent.jpg").toString(),
                    outputPath,
                    800,
                    1
            );
        });
    }

    @Test
    void testWriteFile_Success() throws IOException {
        String fileName = tempDir.resolve("written_file.txt").toString();
        String content = "Test content for write file";

        InputStream inputStream = new ByteArrayInputStream(content.getBytes());

        String result = PicReduce.writeFile(fileName, inputStream);

        assertNotNull(result);
        assertEquals(fileName, result);

        File writtenFile = new File(fileName);
        assertTrue(writtenFile.exists());

        StringBuilder readContent = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(writtenFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                readContent.append(line);
            }
        }
        assertEquals(content, readContent.toString());

        writtenFile.delete();
    }

    @Test
    void testWriteFile_NullFileName() {
        InputStream inputStream = new ByteArrayInputStream("test".getBytes());
        String result = PicReduce.writeFile(null, inputStream);
        assertNull(result);
    }

    @Test
    void testWriteFile_EmptyFileName() {
        InputStream inputStream = new ByteArrayInputStream("test".getBytes());
        String result = PicReduce.writeFile("   ", inputStream);
        assertNull(result);
    }

    @Test
    void testWriteFile_LargeContent() throws IOException {
        String fileName = tempDir.resolve("large_file.bin").toString();
        byte[] largeContent = new byte[10240];
        for (int i = 0; i < largeContent.length; i++) {
            largeContent[i] = (byte) (i % 256);
        }

        InputStream inputStream = new ByteArrayInputStream(largeContent);

        String result = PicReduce.writeFile(fileName, inputStream);

        assertNotNull(result);

        File writtenFile = new File(fileName);
        assertTrue(writtenFile.exists());
        assertEquals(largeContent.length, writtenFile.length());

        writtenFile.delete();
    }
}
