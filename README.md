# Image Processing Demo (Java Swing)

This project is a Java Swing application for interactive image processing. It allows users to apply a variety of filters and transformations to images, visualize results, and experiment with different image processing techniques.

## Features

- Load and save images in common formats (JPG, PNG, BMP, GIF)
- Undo functionality for all operations
- Apply filters: Negative, Shift, Rescale, Random Shift & Rescale, Histogram Equalization
- Arithmetic operations: Add, Subtract, Multiply, Divide (with another image)
- Bitwise operations: AND, OR, XOR, NOT
- Region of Interest (ROI) selection
- Point processing: Log, Power-Law, Random LUT, Bit Plane Slicing
- Convolution filters: Averaging, Weighted Averaging, Laplacian, Roberts, Sobel
- Order-statistics filters: Salt & Pepper noise, Min, Max, Median, Midpoint
- Thresholding: Simple and Automatic
- Compute image statistics (mean, standard deviation)

## How to Run

1. Ensure you have Java (JDK 8 or later) installed.
2. Place an image named `default.jpg` inside an `imgs` folder in the project directory, or use the Open menu to load your own image.
3. Compile the project:
   ```sh
   javac Demo.java
   ```
4. Run the application:
   ```sh
   java Demo
   ```

## Usage

- Use the menu bar to access filters, arithmetic/bitwise operations, ROI, point processing, convolution, statistics, and thresholding.
- Use the Undo option to revert the last operation.
- Save processed images in various formats.

## Screenshot

![alt text](image.png)
![alt text](<Screenshot from 2025-09-17 13-50-17.png>)

## Author

- Mehdi Gourari

---

Feel free to fork, use, and share this project!
