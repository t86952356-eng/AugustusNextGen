package net.augustusnextgen.utils.render;

import com.mojang.blaze3d.pipeline.TextureTarget;

public interface BlurPass {
   void applyMaskedBlur(TextureTarget framebuffer, TextureTarget framebuffer2, int n);

   TextureTarget applyBlurToTextureTarget(TextureTarget framebuffer, int n);
}
