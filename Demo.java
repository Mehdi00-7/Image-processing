import java.io.*;
import java.util.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.*;
import javax.imageio.*;
import javax.swing.*;
import javax.swing.event.*;

public class Demo extends Component implements ActionListener {

    String[] descs = { "Original", "Negative", "Shift", "Rescale", "randomShiftRescale", "Histogram" };
    int opIndex;
    int lastOp;
    private BufferedImage bi, biFiltered;
    private Stack<BufferedImage> undoStack = new Stack<>();
    int w, h;
    JFrame frame;
    JSlider shiftSlider;
    JTextField rescaleTextField;
    JPanel sliderPanel;
    JPanel rescPanel;

    public Demo(JFrame frame) {
        this.frame = frame;
        try {
            bi = ImageIO.read(new File("imgs/default.jpg"));
            w = bi.getWidth(null);
            h = bi.getHeight(null);
            if (bi.getType() != BufferedImage.TYPE_INT_RGB) {
                BufferedImage bi2 = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
                Graphics big = bi2.getGraphics();
                big.drawImage(bi, 0, 0, null);
                biFiltered = bi = bi2;
            } else {
                biFiltered = bi;
            }
        } catch (IOException e) {
            System.out.println("Image could not be read");
            System.exit(1);
        }
    }

    public Dimension getPreferredSize() {
        if (bi != null && biFiltered != null) {
            int totalWidth = bi.getWidth() + biFiltered.getWidth() + 10;
            int maxHeight = Math.max(bi.getHeight(), biFiltered.getHeight());
            return new Dimension(totalWidth, maxHeight);
        }
        return new Dimension(w, h);
    }

    public void paint(Graphics g) {
        filterImage();
        if (bi != null) {
            g.drawImage(bi, 0, 0, null);
        }
        if (biFiltered != null) {
            g.drawImage(biFiltered, bi.getWidth() + 10, 0, null);
        }
    }

    String[] getDescriptions() {
        return descs;
    }

    public String[] getFormats() {
        String[] formats = { "bmp", "gif", "jpeg", "jpg", "png" };
        TreeSet<String> formatSet = new TreeSet<String>();
        for (String s : formats) {
            formatSet.add(s.toLowerCase());
        }
        return formatSet.toArray(new String[0]);
    }

    void setOpIndex(int i) {
        opIndex = i;
    }

    private static int[][][] convertToArray(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int[][][] result = new int[width][height][4];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int p = image.getRGB(x, y);
                result[x][y][0] = (p >> 24) & 0xff;
                result[x][y][1] = (p >> 16) & 0xff;
                result[x][y][2] = (p >> 8) & 0xff;
                result[x][y][3] = p & 0xff;
            }
        }
        return result;
    }

    public BufferedImage convertToBimage(int[][][] TmpArray) {
        int width = TmpArray.length;
        int height = TmpArray[0].length;
        BufferedImage tmpimg = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int p = (TmpArray[x][y][0] << 24) | (TmpArray[x][y][1] << 16) | (TmpArray[x][y][2] << 8)
                        | TmpArray[x][y][3];
                tmpimg.setRGB(x, y, p);
            }
        }
        return tmpimg;
    }

    public BufferedImage ImageNegative(BufferedImage timg) {
        int width = timg.getWidth();
        int height = timg.getHeight();
        int[][][] ImageArray = convertToArray(timg);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                ImageArray[x][y][1] = 255 - ImageArray[x][y][1];
                ImageArray[x][y][2] = 255 - ImageArray[x][y][2];
                ImageArray[x][y][3] = 255 - ImageArray[x][y][3];
            }
        }
        return convertToBimage(ImageArray);
    }

    public void filterImage() {
        if (opIndex == lastOp) {
            return;
        }
        lastOp = opIndex;
        switch (opIndex) {
            case 0:
                biFiltered = bi;
                sliderPanel.setVisible(false);
                rescPanel.setVisible(false);
                return;
            case 1:
                biFiltered = ImageNegative(bi);
                sliderPanel.setVisible(false);
                rescPanel.setVisible(false);
                return;
            case 2:
                sliderPanel.setVisible(true);
                shiftSlider.setVisible(true);
                rescPanel.setVisible(false);
                return;
            case 3:
                sliderPanel.setVisible(false);
                shiftSlider.setVisible(false);
                rescPanel.setVisible(true);
                return;
            case 4:
                biFiltered = randomShiftAndRescale(bi);
                sliderPanel.setVisible(false);
                rescPanel.setVisible(false);
                return;
            case 5:
                biFiltered = HistogramEqu(bi);
                sliderPanel.setVisible(false);
                rescPanel.setVisible(false);
                return;

        }
    }

    public BufferedImage ROI(BufferedImage original) {
        int width = original.getWidth();
        int height = original.getHeight();
        int[][][] imgArray = convertToArray(original);

        BufferedImage mask = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = mask.createGraphics();
        int radius = Math.min(width, height) / 3;
        g.setColor(Color.WHITE);
        g.fillOval(width / 2 - radius, height / 2 - radius, radius * 2, radius * 2);
        g.dispose();
        try {
            BufferedImage mask2 = ImageIO.read(new File("trip.png"));
            int[][][] maskArray = convertToArray(mask2);// or mask if i want to use the one i created
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {

                    int r = 255 - imgArray[x][y][1];
                    int g1 = 255 - imgArray[x][y][2];
                    int b = 255 - imgArray[x][y][3];

                    int roi = maskArray[x][y][1];
                    imgArray[x][y][1] = r & roi;
                    imgArray[x][y][2] = g1 & roi;
                    imgArray[x][y][3] = b & roi;
                }
            }
        } catch (IOException e) {
            System.out.println("Image could not be read");
            System.exit(1);
        }
        return convertToBimage(imgArray);

    }

    private void undo() {
        if ((undoStack.size()) == 0) {
            JOptionPane.showMessageDialog(null, "No operation to undo!");
        } else {
            biFiltered = undoStack.pop();
            repaint();
        }
    }

    private BufferedImage copyImage(BufferedImage image) {
        BufferedImage copy = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics g = copy.getGraphics();
        g.drawImage(image, 0, 0, null);
        g.dispose();
        return copy;
    }

    public BufferedImage randomShiftAndRescale(BufferedImage img) {
        int width = img.getWidth();
        int height = img.getHeight();
        int[][][] pixels = convertToArray(img);
        Random rand = new Random();

        int rmin = pixels[0][0][1];
        int rmax = rmin;
        int gmin = pixels[0][0][2];
        int gmax = gmin;
        int bmin = pixels[0][0][3];
        int bmax = bmin;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int randVal = rand.nextInt(101) - 50;
                for (int c = 1; c <= 3; c++) {
                    pixels[x][y][c] += randVal;
                    if (c == 1) {
                        if (pixels[x][y][c] > rmax) {
                            rmax = pixels[x][y][c];
                        } else if (pixels[x][y][c] < rmin) {
                            rmin = pixels[x][y][c];
                        }
                    } else if (c == 2) {
                        if (pixels[x][y][c] > gmax) {
                            gmax = pixels[x][y][c];
                        } else if (pixels[x][y][c] < gmin) {
                            gmin = pixels[x][y][c];
                        }
                    } else {
                        if (pixels[x][y][c] > bmax) {
                            bmax = pixels[x][y][c];
                        } else if (pixels[x][y][c] < bmin) {
                            bmin = pixels[x][y][c];
                        }
                    }
                }
            }
        }

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                pixels[x][y][1] = 255 * (pixels[x][y][1] - rmin) / (rmax - rmin);
                pixels[x][y][2] = 255 * (pixels[x][y][2] - gmin) / (gmax - gmin);
                pixels[x][y][3] = 255 * (pixels[x][y][3] - bmin) / (bmax - bmin);
            }
        }

        return convertToBimage(pixels);
    }

    public BufferedImage ShiftAndRescale(BufferedImage img) {
        int width = img.getWidth();
        int height = img.getHeight();
        int[][][] pixels = convertToArray(img);

        int rmin = pixels[0][0][1];
        int rmax = rmin;
        int gmin = pixels[0][0][2];
        int gmax = gmin;
        int bmin = pixels[0][0][3];
        int bmax = bmin;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                for (int c = 1; c <= 3; c++) {
                    if (c == 1) {
                        if (pixels[x][y][c] > rmax) {
                            rmax = pixels[x][y][c];
                        } else if (pixels[x][y][c] < rmin) {
                            rmin = pixels[x][y][c];
                        }
                    } else if (c == 2) {
                        if (pixels[x][y][c] > gmax) {
                            gmax = pixels[x][y][c];
                        } else if (pixels[x][y][c] < gmin) {
                            gmin = pixels[x][y][c];
                        }
                    } else {
                        if (pixels[x][y][c] > bmax) {
                            bmax = pixels[x][y][c];
                        } else if (pixels[x][y][c] < bmin) {
                            bmin = pixels[x][y][c];
                        }
                    }
                }
            }
        }

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                pixels[x][y][1] = 255 * (pixels[x][y][1] - rmin) / (rmax - rmin);
                pixels[x][y][2] = 255 * (pixels[x][y][2] - gmin) / (gmax - gmin);
                pixels[x][y][3] = 255 * (pixels[x][y][3] - bmin) / (bmax - bmin);
            }
        }

        return convertToBimage(pixels);
    }

    public BufferedImage rescale(BufferedImage img, double scale) {
        int[][][] array = convertToArray(img);
        int width = img.getWidth();
        int height = img.getHeight();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                for (int c = 1; c <= 3; c++) {
                    array[x][y][c] = (int) (array[x][y][c] * scale);
                    if (array[x][y][c] < 0) {
                        array[x][y][c] = 0;
                    } else if (array[x][y][c] > 255) {
                        array[x][y][c] = 255;
                    }
                }
            }
        }
        return convertToBimage(array);
    }

    public BufferedImage shift(BufferedImage img, int shift) {
        int[][][] array = convertToArray(img);
        int width = img.getWidth();
        int height = img.getHeight();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                for (int c = 1; c <= 3; c++) {
                    array[x][y][c] = array[x][y][c] + shift;
                    if (array[x][y][c] < 0) {
                        array[x][y][c] = 0;
                    } else if (array[x][y][c] > 255) {
                        array[x][y][c] = 255;
                    }

                }
            }
        }
        return convertToBimage(array);
    }

    public BufferedImage add(BufferedImage img1, BufferedImage img2) {
        return operations(img1, img2, "add");
    }

    public BufferedImage substract(BufferedImage img1, BufferedImage img2) {
        return operations(img1, img2, "subtract");
    }

    public BufferedImage multiply(BufferedImage img1, BufferedImage img2) {
        return operations(img1, img2, "multiply");
    }

    public BufferedImage divide(BufferedImage img1, BufferedImage img2) {
        return operations(img1, img2, "divide");
    }

    public BufferedImage operations(BufferedImage img1, BufferedImage img2, String op) {
        int[][][] p1 = convertToArray(img1);
        int[][][] p2 = convertToArray(img2);
        int width = img1.getWidth();
        int height = img1.getHeight();
        int[][][] res = new int[width][height][4];
        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++)
                for (int c = 1; c <= 3; c++) {
                    if (x < p2.length && y < p2[0].length) {
                        if (op.equals("add"))
                            res[x][y][c] = p1[x][y][c] + p2[x][y][c];
                        else if (op.equals("subtract"))
                            res[x][y][c] = p1[x][y][c] - p2[x][y][c];
                        else if (op.equals("multiply"))
                            res[x][y][c] = p1[x][y][c] * p2[x][y][c];
                        else if (op.equals("divide"))
                            res[x][y][c] = (p2[x][y][c] == 0) ? p1[x][y][c] : (p1[x][y][c] / p2[x][y][c]);
                    } else {
                        res[x][y][c] = p1[x][y][c];
                    }
                }
        return ShiftAndRescale(convertToBimage(res));
    }

    public BufferedImage And(BufferedImage img1, BufferedImage img2) {
        return bitwiseOperations(img1, img2, "and");
    }

    public BufferedImage Or(BufferedImage img1, BufferedImage img2) {
        return bitwiseOperations(img1, img2, "or");
    }

    public BufferedImage Xor(BufferedImage img1, BufferedImage img2) {
        return bitwiseOperations(img1, img2, "xor");
    }

    public BufferedImage Not(BufferedImage img1) {
        int[][][] p = convertToArray(img1);
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++)
                for (int c = 1; c <= 3; c++)
                    p[x][y][c] = ~p[x][y][c] & 0xff;
        return convertToBimage(p);
    }

    public BufferedImage bitwiseOperations(BufferedImage img1, BufferedImage img2, String op) {
        int[][][] p1 = convertToArray(img1);
        int[][][] p2 = convertToArray(img2);
        int width = img1.getWidth();
        int height = img1.getHeight();
        int[][][] res = new int[width][height][4];
        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++)
                for (int c = 1; c <= 3; c++) {
                    if (x < p2.length && y < p2[0].length) {
                        if (op.equals("and"))
                            res[x][y][c] = p1[x][y][c] & p2[x][y][c];
                        else if (op.equals("or"))
                            res[x][y][c] = p1[x][y][c] | p2[x][y][c];
                        else if (op.equals("xor"))
                            res[x][y][c] = p1[x][y][c] ^ p2[x][y][c];
                    } else {
                        res[x][y][c] = p1[x][y][c];
                    }
                }
        return ShiftAndRescale(convertToBimage(res));
    }

    public BufferedImage Log(BufferedImage original) {
        int[][][] imgArray = convertToArray(original);
        int width = original.getWidth();
        int height = original.getHeight();

        double c = 255.0 / Math.log(1 + 255);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                for (int k = 1; k <= 3; k++) {
                    int r = imgArray[x][y][k];
                    int s = (int) (c * Math.log(1 + r));
                    imgArray[x][y][k] = Math.min(255, Math.max(0, s));
                }
            }
        }

        return convertToBimage(imgArray);
    }

    public BufferedImage PowerLaw(BufferedImage original, double gamma) {
        int[][][] imgArray = convertToArray(original);
        int width = original.getWidth();
        int height = original.getHeight();

        double c = Math.pow(255, 1 - gamma);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                for (int k = 1; k <= 3; k++) {
                    int r = imgArray[x][y][k];
                    int s = (int) (c * Math.pow(r, gamma));
                    imgArray[x][y][k] = Math.min(255, Math.max(0, s));
                }
            }
        }

        return convertToBimage(imgArray);
    }

    public BufferedImage RandomLut(BufferedImage original) {
        int width = original.getWidth();
        int height = original.getHeight();
        int[][][] imgArray = convertToArray(original);

        int[] LookUpTable = new int[256];
        for (int i = 0; i < 256; i++) {
            LookUpTable[i] = (int) (Math.random() * 256);
        }

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                for (int k = 1; k <= 3; k++) {
                    int r = imgArray[x][y][k];
                    imgArray[x][y][k] = LookUpTable[r];
                }
            }
        }

        return convertToBimage(imgArray);
    }

    public BufferedImage bitSlicing(BufferedImage image, int k) {
        int width = image.getWidth();
        int height = image.getHeight();
        BufferedImage output = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int pixel = image.getRGB(x, y);
                int r = (pixel >> 16) & 0xff;
                int g = (pixel >> 8) & 0xff;
                int b = pixel & 0xff;

                int rBit = ((r >> k) & 1) * 255;
                int gBit = ((g >> k) & 1) * 255;
                int bBit = ((b >> k) & 1) * 255;

                int newPixel = (rBit << 16) | (gBit << 8) | bBit;
                output.setRGB(x, y, newPixel);
            }
        }
        return output;
    }

    public BufferedImage HistogramEqu(BufferedImage image) {
        int[][][] ImageArray = convertToArray(image);
        int height = image.getHeight();
        int width = image.getWidth();

        int[] HistogramR = new int[256];
        int[] HistogramG = new int[256];
        int[] HistogramB = new int[256];
        float[] cdfR = new float[256];
        float[] cdfG = new float[256];
        float[] cdfB = new float[256];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                HistogramR[ImageArray[x][y][1]]++;
                HistogramG[ImageArray[x][y][2]]++;
                HistogramB[ImageArray[x][y][3]]++;
            }
        }

        int totalPixels = width * height;
        cdfR[0] = (float) HistogramR[0] / totalPixels;
        cdfG[0] = (float) HistogramG[0] / totalPixels;
        cdfB[0] = (float) HistogramB[0] / totalPixels;

        for (int i = 1; i < 256; i++) {
            cdfR[i] = cdfR[i - 1] + (float) HistogramR[i] / totalPixels;
            cdfG[i] = cdfG[i - 1] + (float) HistogramG[i] / totalPixels;
            cdfB[i] = cdfB[i - 1] + (float) HistogramB[i] / totalPixels;
        }

        int[] lukR = new int[256];
        int[] lutG = new int[256];
        int[] lutB = new int[256];

        for (int i = 0; i < 256; i++) {
            lukR[i] = Math.round(255 * cdfR[i]);
            lutG[i] = Math.round(255 * cdfG[i]);
            lutB[i] = Math.round(255 * cdfB[i]);
        }

        int[][][] output = new int[width][height][4];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                output[x][y][0] = ImageArray[x][y][0];
                output[x][y][1] = lukR[ImageArray[x][y][1]];
                output[x][y][2] = lutG[ImageArray[x][y][2]];
                output[x][y][3] = lutB[ImageArray[x][y][3]];
            }
        }

        return convertToBimage(output);
    }

    public BufferedImage applyRGBConvolution(BufferedImage image, float[][] Mask, boolean enhancement,
            boolean absValue, boolean dualMask, float[][] Mask2) {

        int width = image.getWidth();
        int height = image.getHeight();
        int[][][] ImageArray1 = convertToArray(image);
        int[][][] ImageArray2 = convertToArray(image);
        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {

                float r = 0, g = 0, b = 0;
                float r2 = 0, g2 = 0, b2 = 0;

                for (int s = -1; s <= 1; s++) {
                    for (int t = -1; t <= 1; t++) {
                        float w = Mask[1 - s][1 - t];
                        r += w * ImageArray1[x + s][y + t][1];
                        g += w * ImageArray1[x + s][y + t][2];
                        b += w * ImageArray1[x + s][y + t][3];
                        if (dualMask && Mask2 != null) {
                            float w2 = Mask2[1 - s][1 - t];
                            r2 += w2 * ImageArray1[x + s][y + t][1];
                            g2 += w2 * ImageArray1[x + s][y + t][2];
                            b2 += w2 * ImageArray1[x + s][y + t][3];
                        }
                    }
                }
                if (dualMask) {
                    r = Math.abs(r) + Math.abs(r2);
                    g = Math.abs(g) + Math.abs(g2);
                    b = Math.abs(b) + Math.abs(b2);
                }
                if (enhancement) {
                    r = ImageArray1[x][y][1] - r;
                    g = ImageArray1[x][y][2] - g;
                    b = ImageArray1[x][y][3] - b;
                }
                if (absValue && !dualMask) {
                    r = Math.abs(r);
                    g = Math.abs(g);
                    b = Math.abs(b);
                }

                int ir = Math.round(r);
                int ig = Math.round(g);
                int ib = Math.round(b);

                if (ir > 255) {
                    ir = 255;
                } else if (ir < 0) {
                    ir = 0;
                }
                if (ig > 255) {
                    ig = 255;
                } else if (ig < 0) {
                    ig = 0;
                }
                if (ib > 255) {
                    ib = 255;
                } else if (ib < 0) {
                    ib = 0;
                }
                ImageArray2[x][y][1] = ir;
                ImageArray2[x][y][2] = ig;
                ImageArray2[x][y][3] = ib;
            }
        }
        return convertToBimage(ImageArray2);
    }

    public BufferedImage SaltAndPepper(BufferedImage image) {
        int[][][] img = convertToArray(image);
        Random rand = new Random();
        int width = image.getWidth();
        int height = image.getHeight();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (rand.nextDouble() < 0.05) {
                    int val;
                    if (rand.nextBoolean()) {
                        val = 0;
                    } else {
                        val = 255;
                    }
                    img[x][y][1] = val;
                    img[x][y][2] = val;
                    img[x][y][3] = val;
                }
            }
        }

        return convertToBimage(img);
    }

    public BufferedImage MinFilter(BufferedImage image) {
        int[][][] img = convertToArray(image);
        int width = image.getWidth();
        int height = image.getHeight();
        int[][][] output = new int[width][height][4];

        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                int min = 255;
                for (int j = -1; j <= 1; j++) {
                    for (int i = -1; i <= 1; i++) {
                        if (img[x + i][y + j][1] < min) {
                            min = img[x + i][y + j][1];
                        }
                    }
                }

                output[x][y][0] = 255;
                output[x][y][1] = min;
                output[x][y][2] = min;
                output[x][y][3] = min;
            }
        }
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (x == 0 || y == 0 || x == width - 1 || y == height - 1) {
                    output[x][y][0] = img[x][y][0];
                    output[x][y][1] = img[x][y][1];
                    output[x][y][2] = img[x][y][2];
                    output[x][y][3] = img[x][y][3];
                }
            }
        }

        return convertToBimage(output);
    }

    public BufferedImage MaxFilter(BufferedImage image) {
        int[][][] img = convertToArray(image);
        int width = image.getWidth();
        int height = image.getHeight();
        int[][][] output = new int[width][height][4];

        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                int max = 0;
                for (int j = -1; j <= 1; j++) {
                    for (int i = -1; i <= 1; i++) {
                        if (img[x + i][y + j][1] > max) {
                            max = img[x + i][y + j][1];
                        }
                    }
                }

                output[x][y][0] = 255;
                output[x][y][1] = max;
                output[x][y][2] = max;
                output[x][y][3] = max;
            }
        }
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (x == 0 || y == 0 || x == width - 1 || y == height - 1) {
                    output[x][y][0] = img[x][y][0];
                    output[x][y][1] = img[x][y][1];
                    output[x][y][2] = img[x][y][2];
                    output[x][y][3] = img[x][y][3];
                }
            }
        }

        return convertToBimage(output);
    }

    public BufferedImage MidpointFilter(BufferedImage image) {
        int[][][] img = convertToArray(image);
        int width = image.getWidth();
        int height = image.getHeight();
        int[][][] output = new int[width][height][4];

        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                int min = 255;
                int max = 0;
                for (int j = -1; j <= 1; j++) {
                    for (int i = -1; i <= 1; i++) {
                        int val = img[x + i][y + j][1];
                        if (val < min)
                            min = val;
                        if (val > max)
                            max = val;
                    }
                }

                int midpoint = (min + max) / 2;
                output[x][y][0] = 255;
                output[x][y][1] = midpoint;
                output[x][y][2] = midpoint;
                output[x][y][3] = midpoint;
            }
        }
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (x == 0 || y == 0 || x == width - 1 || y == height - 1) {
                    output[x][y][0] = img[x][y][0];
                    output[x][y][1] = img[x][y][1];
                    output[x][y][2] = img[x][y][2];
                    output[x][y][3] = img[x][y][3];
                }
            }
        }

        return convertToBimage(output);
    }

    public BufferedImage MedianFilter(BufferedImage image) {
        int[][][] img = convertToArray(image);
        int width = image.getWidth();
        int height = image.getHeight();
        int[][][] output = new int[width][height][4];

        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                for (int c = 1; c <= 3; c++) {
                    int[] values = new int[9];
                    int index = 0;

                    for (int j = -1; j <= 1; j++) {
                        for (int i = -1; i <= 1; i++) {
                            values[index++] = img[x + i][y + j][c];
                        }
                    }

                    Arrays.sort(values);
                    output[x][y][c] = values[4];
                }
                output[x][y][0] = 255;
            }
        }
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (x == 0 || y == 0 || x == width - 1 || y == height - 1) {
                    output[x][y][0] = img[x][y][0];
                    output[x][y][1] = img[x][y][1];
                    output[x][y][2] = img[x][y][2];
                    output[x][y][3] = img[x][y][3];
                }
            }
        }

        return convertToBimage(output);
    }

    public void computeMeanAndStd(BufferedImage image) {
        int[][][] img = convertToArray(image);
        int width = image.getWidth();
        int height = image.getHeight();
        int[] histogram = new int[256];
        int total = width * height;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int gray = (img[x][y][1] + img[x][y][2] + img[x][y][3]) / 3;
                histogram[gray]++;
            }
        }

        double mean = 0;
        double std = 0;

        for (int i = 0; i < 256; i++) {
            double prob = (double) histogram[i] / total;
            mean += i * prob;
            std += i * i * prob;
        }

        std = Math.sqrt(std - mean * mean);

        JOptionPane.showMessageDialog(null,
                "Mean: " + String.format("%.2f", mean) + "\nStandard Deviation: " + String.format("%.2f", std));
    }

    public BufferedImage simpleThreshold(BufferedImage img, int thresh) {
        int[][][] arr = convertToArray(img);
        int w = img.getWidth();
        int h = img.getHeight();

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int avg = (arr[x][y][1] + arr[x][y][2] + arr[x][y][3]) / 3;
                int val;
                if (avg > thresh) {
                    val = 255;
                } else {
                    val = 0;
                }

                arr[x][y][1] = val;
                arr[x][y][2] = val;
                arr[x][y][3] = val;
            }
        }

        return convertToBimage(arr);
    }

    public BufferedImage autoThreshold(BufferedImage img) {
        int[][][] array = convertToArray(img);
        int width = img.getWidth();
        int height = img.getHeight();

        int[] grayValues = new int[width * height];
        int index = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int r = array[x][y][1];
                int g = array[x][y][2];
                int b = array[x][y][3];
                int gray = (r + g + b) / 3;
                grayValues[index] = gray;
                index++;
            }
        }
        int T = 128;
        boolean stop = false;
        while (!stop) {
            int sumLow = 0;
            int sumHigh = 0;
            int countLow = 0;
            int countHigh = 0;

            for (int i = 0; i < grayValues.length; i++) {
                if (grayValues[i] < T) {
                    sumLow += grayValues[i];
                    countLow++;
                } else {
                    sumHigh += grayValues[i];
                    countHigh++;
                }
            }

            int meanLow = 0;
            int meanHigh = 0;
            if (countLow > 0) {
                meanLow = sumLow / countLow;
            }
            if (countHigh > 0) {
                meanHigh = sumHigh / countHigh;
            }

            int newT = (meanLow + meanHigh) / 2;

            if (newT == T) {
                stop = true;
            } else {
                T = newT;
            }
        }

        return simpleThreshold(img, T);
    }

    private void loadImage() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                BufferedImage img = ImageIO.read(chooser.getSelectedFile());
                bi = img;
                biFiltered = img;
                w = bi.getWidth();
                h = bi.getHeight();
                undoStack.clear();
                lastOp = -1;
                repaint();
                frame.pack();
            } catch (IOException ex) {
                System.out.println("Failed to load image.");
            }
        }
    }

    public void actionPerformed(ActionEvent e) {
        String cmd = e.getActionCommand();

        if (cmd.equals("SetFilter")) {
            undoStack.push(copyImage(biFiltered));
            setOpIndex(((JComboBox) e.getSource()).getSelectedIndex());
            repaint();
            frame.pack();
        } else if (cmd.equals("Formats")) {
            String format = (String) ((JComboBox) e.getSource()).getSelectedItem();
            File saveFile = new File("savedimage." + format);
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(saveFile);
            int rval = chooser.showSaveDialog(frame);
            if (rval == JFileChooser.APPROVE_OPTION) {
                saveFile = chooser.getSelectedFile();
                try {
                    ImageIO.write(biFiltered, format, saveFile);
                } catch (IOException ex) {
                    System.out.println("Failed to save image.");
                }
            }
        } else if (cmd.equals("Undo")) {
            undo();
        } else if (cmd.equals("Open")) {
            loadImage();
        } else if (cmd.equals("ApplyShift")) {
            undoStack.push(copyImage(biFiltered));
            biFiltered = shift(bi, shiftSlider.getValue());
            repaint();
        } else if (cmd.equals("ApplyRescale")) {
            try {
                double scale = Double.parseDouble(rescaleTextField.getText());
                if (scale < 0 || scale > 2) {
                    JOptionPane.showMessageDialog(frame, "Please enter a value between 0 and 2");
                    return;
                }
                undoStack.push(copyImage(biFiltered));
                biFiltered = rescale(bi, scale);
                repaint();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(frame, "Please enter a valid number");
            }
        } else if (cmd.equals("ROI")) {
            undoStack.push(copyImage(biFiltered));
            biFiltered = ROI(bi);
            repaint();
        } else if (cmd.equals("Add") || cmd.equals("Subtract") || cmd.equals("Multiply") || cmd.equals("Divide")
                || cmd.equals("AND") || cmd.equals("OR") || cmd.equals("XOR")) {
            JFileChooser chooser = new JFileChooser();
            int result = chooser.showOpenDialog(frame);
            if (result == JFileChooser.APPROVE_OPTION) {
                try {
                    BufferedImage img2 = ImageIO.read(chooser.getSelectedFile());
                    if (img2 == null) {
                        JOptionPane.showMessageDialog(frame,
                                "Failed to load the second image. Unsupported format or corrupted file.");
                        return;
                    }
                    undoStack.push(copyImage(biFiltered));
                    if (cmd.equals("Add"))
                        biFiltered = add(bi, img2);
                    else if (cmd.equals("Subtract"))
                        biFiltered = substract(bi, img2);
                    else if (cmd.equals("Multiply"))
                        biFiltered = multiply(bi, img2);
                    else if (cmd.equals("Divide"))
                        biFiltered = divide(bi, img2);
                    else if (cmd.equals("AND"))
                        biFiltered = And(bi, img2);
                    else if (cmd.equals("OR"))
                        biFiltered = Or(bi, img2);
                    else if (cmd.equals("XOR"))
                        biFiltered = Xor(bi, img2);
                    repaint();
                } catch (IOException ex) {
                    JOptionPane.showMessageDialog(frame, "Failed to read the second image.");
                }
            }
        } else if (cmd.equals("NOT")) {
            undoStack.push(copyImage(biFiltered));
            biFiltered = Not(bi);
            repaint();
        } else if (cmd.equals("Log")) {
            undoStack.push(copyImage(biFiltered));
            biFiltered = Log(bi);
            repaint();
        } else if (cmd.equals("PowerLow")) {
            undoStack.push(copyImage(biFiltered));
            biFiltered = PowerLaw(bi, 1.5);
            repaint();
        } else if (cmd.equals("RandomLut")) {
            undoStack.push(copyImage(biFiltered));
            biFiltered = RandomLut(bi);
            repaint();
        } else if (cmd.equals("BitSlicing")) {
            JTextField textField = new JTextField(5);
            JPanel panel = new JPanel();
            panel.add(new JLabel("Enter bit plane (0-7):"));
            panel.add(textField);

            int result = JOptionPane.showConfirmDialog(
                    null, panel, "Bit Plane Slicing", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);

            if (result == JOptionPane.OK_OPTION) {
                try {
                    int bit = Integer.parseInt(textField.getText());
                    if (bit >= 0 && bit <= 7) {
                        undoStack.push(copyImage(biFiltered));
                        biFiltered = bitSlicing(bi, bit);
                        repaint();
                    } else {
                        JOptionPane.showMessageDialog(null, "Enter number 0 to 7.");
                    }
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(null, "Please enter a valid number.");
                }
            }

        } else if (cmd.equals("Averaging")) {
            undoStack.push(copyImage(biFiltered));
            biFiltered = applyRGBConvolution(bi, new float[][] {
                    { 1 / 9f, 1 / 9f, 1 / 9f },
                    { 1 / 9f, 1 / 9f, 1 / 9f },
                    { 1 / 9f, 1 / 9f, 1 / 9f }
            }, false, false, false, null);
            repaint();
        } else if (cmd.equals("Weighted Averaging")) {
            undoStack.push(copyImage(biFiltered));
            biFiltered = applyRGBConvolution(bi, new float[][] {
                    { 1 / 16f, 2 / 16f, 1 / 16f },
                    { 2 / 16f, 4 / 16f, 2 / 16f },
                    { 1 / 16f, 2 / 16f, 1 / 16f }
            }, false, false, false, null);
            repaint();
        } else if (cmd.equals("4N Laplacian")) {
            undoStack.push(copyImage(biFiltered));
            biFiltered = applyRGBConvolution(bi, new float[][] {
                    { 0, -1, 0 },
                    { -1, 4, -1 },
                    { 0, -1, 0 }
            }, false, true, false, null);
            repaint();
        } else if (cmd.equals("8N Laplacian")) {
            undoStack.push(copyImage(biFiltered));
            biFiltered = applyRGBConvolution(bi, new float[][] {
                    { -1, -1, -1 },
                    { -1, 8, -1 },
                    { -1, -1, -1 }
            }, false, true, false, null);
            repaint();
        } else if (cmd.equals("4N Laplacian Enhancement")) {
            undoStack.push(copyImage(biFiltered));
            biFiltered = applyRGBConvolution(bi, new float[][] {
                    { 0, -1, 0 },
                    { -1, 5, -1 },
                    { 0, -1, 0 }
            }, true, false, false, null);
            repaint();
        } else if (cmd.equals("8N Laplacian Enhancement")) {
            undoStack.push(copyImage(biFiltered));
            biFiltered = applyRGBConvolution(bi, new float[][] {
                    { -1, -1, -1 },
                    { -1, 9, -1 },
                    { -1, -1, -1 }
            }, true, false, false, null);
            repaint();
        } else if (cmd.equals("Roberts")) {
            undoStack.push(copyImage(biFiltered));
            float[][] roberts1 = {
                    { 0, 0, 0 },
                    { 0, 0, -1 },
                    { 0, 1, 0 }
            };
            float[][] roberts2 = {
                    { 0, 0, 0 },
                    { 0, -1, 0 },
                    { 0, 0, 1 }
            };
            biFiltered = applyRGBConvolution(bi, roberts1, false, false, true, roberts2);
            repaint();
        } else if (cmd.equals("Sobel X")) {
            undoStack.push(copyImage(biFiltered));
            biFiltered = applyRGBConvolution(bi, new float[][] {
                    { -1, 0, 1 },
                    { -2, 0, 2 },
                    { -1, 0, 1 }
            }, false, true, false, null);
            repaint();
        } else if (cmd.equals("Sobel Y")) {
            undoStack.push(copyImage(biFiltered));
            biFiltered = applyRGBConvolution(bi, new float[][] {
                    { -1, -2, -1 },
                    { 0, 0, 0 },
                    { 1, 2, 1 }
            }, false, true, false, null);
            repaint();

        } else if (cmd.equals("saltAndPepper")) {
            undoStack.push(copyImage(biFiltered));
            biFiltered = SaltAndPepper(bi);
            repaint();
        } else if (cmd.equals("minFilter")) {
            undoStack.push(copyImage(biFiltered));
            biFiltered = MinFilter(bi);
            repaint();
        } else if (cmd.equals("maxFilter")) {
            undoStack.push(copyImage(biFiltered));
            biFiltered = MaxFilter(bi);
            repaint();
        } else if (cmd.equals("medianFilter")) {
            undoStack.push(copyImage(biFiltered));
            biFiltered = MedianFilter(bi);
            repaint();
        } else if (cmd.equals("midpointFilter")) {
            undoStack.push(copyImage(biFiltered));
            biFiltered = MidpointFilter(bi);
            repaint();
        } else if (cmd.equals("stats")) {
            computeMeanAndStd(bi);
        } else if (cmd.equals("simpleThreshold")) {
            String input = JOptionPane.showInputDialog("Enter threshold (0-255):");
            try {
                int t = Integer.parseInt(input);
                if (t < 0 || t > 255)
                    throw new NumberFormatException();
                undoStack.push(copyImage(biFiltered));
                biFiltered = simpleThreshold(bi, t);
                repaint();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(null, "Please enter a valid number between 0 and 255");
            }
        } else if (cmd.equals("autoThreshold")) {
            undoStack.push(copyImage(biFiltered));
            biFiltered = autoThreshold(bi);
            repaint();
        }

    }

    public static void main(String[] args) {
        JFrame f = new JFrame("Image Processing Demo - With Undo and Filters");
        Demo de = new Demo(f);

        JMenuBar menuBar = new JMenuBar();
        menuBar.setLayout(new FlowLayout(FlowLayout.LEFT));

        JMenu fileMenu = new JMenu("File");
        JMenuItem openItem = new JMenuItem("Open");
        JMenuItem undoItem = new JMenuItem("Undo");
        fileMenu.add(openItem);
        fileMenu.add(undoItem);
        menuBar.add(fileMenu);
        f.setJMenuBar(menuBar);

        openItem.setActionCommand("Open");
        openItem.addActionListener(de);
        undoItem.setActionCommand("Undo");
        undoItem.addActionListener(de);

        f.add("Center", de);

        JComboBox choices = new JComboBox(de.getDescriptions());
        choices.setActionCommand("SetFilter");
        choices.addActionListener(de);

        JComboBox formats = new JComboBox(de.getFormats());
        formats.setActionCommand("Formats");
        formats.addActionListener(de);

        de.sliderPanel = new JPanel();
        de.sliderPanel.setLayout(new FlowLayout());

        de.shiftSlider = new JSlider(JSlider.HORIZONTAL, -200, 200, 0);
        de.shiftSlider.setMajorTickSpacing(10);
        de.shiftSlider.setPaintTicks(true);
        de.shiftSlider.setPaintLabels(true);
        JButton shiftButton = new JButton("Apply Shift");
        shiftButton.setActionCommand("ApplyShift");
        shiftButton.addActionListener(de);
        de.sliderPanel.add(new JLabel("Shift Value:"));
        de.sliderPanel.add(de.shiftSlider);
        de.sliderPanel.add(shiftButton);

        de.sliderPanel.setVisible(false);

        JPanel panel = new JPanel();
        panel.setLayout(new FlowLayout());
        panel.add(choices);
        panel.add(new JLabel("Save As"));
        panel.add(formats);

        de.rescPanel = new JPanel();
        de.rescPanel.setLayout(new FlowLayout());

        de.rescaleTextField = new JTextField("1.0", 5);
        JButton rescaleButton = new JButton("Apply Rescale");
        rescaleButton.setActionCommand("ApplyRescale");
        rescaleButton.addActionListener(de);
        de.rescPanel.add(new JLabel("Rescale Factor (0-2):"));
        de.rescPanel.add(de.rescaleTextField);
        de.rescPanel.add(rescaleButton);

        de.rescPanel.setVisible(false);

        JMenu arithmeticMenu = new JMenu("Arithmetic");
        JMenuItem addItem = new JMenuItem("Add");
        JMenuItem subtractItem = new JMenuItem("Subtract");
        JMenuItem multiplyItem = new JMenuItem("Multiply");
        JMenuItem divideItem = new JMenuItem("Divide");
        arithmeticMenu.add(addItem);
        arithmeticMenu.add(subtractItem);
        arithmeticMenu.add(multiplyItem);
        arithmeticMenu.add(divideItem);

        JMenu bitwiseMenu = new JMenu("Bitwise");
        JMenuItem notItem = new JMenuItem("NOT");
        JMenuItem andItem = new JMenuItem("AND");
        JMenuItem orItem = new JMenuItem("OR");
        JMenuItem xorItem = new JMenuItem("XOR");
        bitwiseMenu.add(notItem);
        bitwiseMenu.add(andItem);
        bitwiseMenu.add(orItem);
        bitwiseMenu.add(xorItem);

        JMenu roiMenu = new JMenu("ROI");
        JMenuItem roiAlphaItem = new JMenuItem("Alpha Channel ROI");
        roiMenu.add(roiAlphaItem);

        JMenu pointMenu = new JMenu("Point Processing");
        JMenuItem logItem = new JMenuItem("Log Transform");
        JMenuItem powerItem = new JMenuItem("Power-Law Transform");
        JMenuItem lutItem = new JMenuItem("Random LUT");
        JMenuItem bitSliceItem = new JMenuItem("Bit Plane Slicing");

        pointMenu.add(logItem);
        pointMenu.add(powerItem);
        pointMenu.add(lutItem);
        pointMenu.add(bitSliceItem);

        menuBar.add(arithmeticMenu);
        menuBar.add(bitwiseMenu);
        menuBar.add(roiMenu);
        menuBar.add(pointMenu);

        // Add action listeners
        addItem.setActionCommand("Add");
        subtractItem.setActionCommand("Subtract");
        multiplyItem.setActionCommand("Multiply");
        divideItem.setActionCommand("Divide");
        notItem.setActionCommand("NOT");
        andItem.setActionCommand("AND");
        orItem.setActionCommand("OR");
        xorItem.setActionCommand("XOR");
        roiAlphaItem.setActionCommand("ROI");

        addItem.addActionListener(de);
        subtractItem.addActionListener(de);
        multiplyItem.addActionListener(de);
        divideItem.addActionListener(de);
        notItem.addActionListener(de);
        andItem.addActionListener(de);
        orItem.addActionListener(de);
        xorItem.addActionListener(de);
        roiAlphaItem.addActionListener(de);
        logItem.setActionCommand("Log");
        powerItem.setActionCommand("PowerLow");
        lutItem.setActionCommand("RandomLut");
        bitSliceItem.setActionCommand("BitSlicing");

        JMenu convulations = new JMenu("Convolution ");

        String[] filters = {
                "Averaging", "Weighted Averaging", "4N Laplacian", "8N Laplacian",
                "4N Laplacian Enhancement", "8N Laplacian Enhancement",
                "Roberts", "Sobel X", "Sobel Y"
        };

        for (String label : filters) {
            JMenuItem item = new JMenuItem(label);
            item.addActionListener(de);
            convulations.add(item);
        }
        menuBar.add(convulations);

        logItem.addActionListener(de);
        powerItem.addActionListener(de);
        lutItem.addActionListener(de);
        bitSliceItem.addActionListener(de);

        JMenu statMenu = new JMenu("order statistics");
        JMenuItem SaltAndPepperItem = new JMenuItem("Salt and Pepper");

        statMenu.add(SaltAndPepperItem);
        SaltAndPepperItem.setActionCommand("saltAndPepper");
        SaltAndPepperItem.addActionListener(de);

        JMenuItem MinFilterItem = new JMenuItem("Min filter");

        statMenu.add(MinFilterItem);
        MinFilterItem.setActionCommand("minFilter");
        MinFilterItem.addActionListener(de);

        JMenuItem MaxFilterItem = new JMenuItem("Max filter");

        statMenu.add(MaxFilterItem);
        MaxFilterItem.setActionCommand("maxFilter");
        MaxFilterItem.addActionListener(de);

        JMenuItem MidpointFilterItem = new JMenuItem("Midpoint filter");

        statMenu.add(MidpointFilterItem);
        MidpointFilterItem.setActionCommand("midpointFilter");
        MidpointFilterItem.addActionListener(de);

        JMenuItem MedianFilterItem = new JMenuItem("Median filter");

        statMenu.add(MedianFilterItem);
        MedianFilterItem.setActionCommand("medianFilter");
        MedianFilterItem.addActionListener(de);

        JMenu thresholdMenu = new JMenu("Thresholding");
        JMenuItem statsItem = new JMenuItem("Mean & Std");
        statsItem.setActionCommand("stats");
        statsItem.addActionListener(de);
        thresholdMenu.add(statsItem);

        JMenuItem simpleThreshItem = new JMenuItem("Simple Threshold");
        simpleThreshItem.setActionCommand("simpleThreshold");
        simpleThreshItem.addActionListener(de);
        thresholdMenu.add(simpleThreshItem);

        JMenuItem autoThreshItem = new JMenuItem("Auto Threshold");
        autoThreshItem.setActionCommand("autoThreshold");
        autoThreshItem.addActionListener(de);
        thresholdMenu.add(autoThreshItem);

        menuBar.add(statMenu);
        menuBar.add(thresholdMenu);

        f.add("North", panel);

        f.add("East", de.rescPanel);
        f.add("South", de.sliderPanel);

        f.addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                System.exit(0);
            }
        });

        f.pack();
        f.setVisible(true);
    }
}