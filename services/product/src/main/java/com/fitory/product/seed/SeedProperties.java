package com.fitory.product.seed;

import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("fitory.seed")
public record SeedProperties(int productCount, int brandCount, long randomSeed, boolean writeImages, Path imageDir) {
}
