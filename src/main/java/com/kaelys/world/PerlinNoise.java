package com.kaelys.world;

import java.util.Random;

/** Bruit de Perlin 2D : donne des valeurs "aléatoires mais douces" entre -1 et 1. */
public class PerlinNoise {

    private final int[] p = new int[512];

    public PerlinNoise(long graine) {
        int[] perm = new int[256];
        for (int i = 0; i < 256; i++) perm[i] = i;

        // On mélange les nombres 0..255 selon la graine
        Random random = new Random(graine);
        for (int i = 255; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int tmp = perm[i];
            perm[i] = perm[j];
            perm[j] = tmp;
        }
        for (int i = 0; i < 512; i++) p[i] = perm[i & 255];
    }

    public double bruit(double x, double y) {
        int xi = (int) Math.floor(x) & 255;
        int yi = (int) Math.floor(y) & 255;
        double xf = x - Math.floor(x);
        double yf = y - Math.floor(y);
        double u = adoucir(xf);
        double v = adoucir(yf);

        int aa = p[p[xi] + yi];
        int ab = p[p[xi] + yi + 1];
        int ba = p[p[xi + 1] + yi];
        int bb = p[p[xi + 1] + yi + 1];

        double x1 = melanger(gradient(aa, xf, yf),     gradient(ba, xf - 1, yf),     u);
        double x2 = melanger(gradient(ab, xf, yf - 1), gradient(bb, xf - 1, yf - 1), u);
        return melanger(x1, x2, v);
    }

    private static double adoucir(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private static double melanger(double a, double b, double t) {
        return a + t * (b - a);
    }

    private static double gradient(int hash, double x, double y) {
        switch (hash & 7) {
            case 0:  return  x + y;
            case 1:  return -x + y;
            case 2:  return  x - y;
            case 3:  return -x - y;
            case 4:  return  x;
            case 5:  return -x;
            case 6:  return  y;
            default: return -y;
        }
    }
}