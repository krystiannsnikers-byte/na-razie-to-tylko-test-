"""Turns the 1.21.1 sources into 1.20.x sources. Run inside the prepared project folder."""
import re, sys
from pathlib import Path

version = sys.argv[1]
J = Path("src/main/java/gg/biki/mod")

def rep(path, old, new, count=1):
    p = J / path
    s = p.read_text(encoding="utf-8")
    if old not in s:
        raise SystemExit(f"port {version}: brak fragmentu w {path}: {old[:60]}")
    p.write_text(s.replace(old, new, count), encoding="utf-8")

# Identifier factories arrived in 1.21.
for p in J.rglob("*.java"):
    s = p.read_text(encoding="utf-8")
    s = re.sub(r"\bIdentifier\.of\(", "new Identifier(", s)
    s = re.sub(r"\bIdentifier\.ofVanilla\(", "new Identifier(", s)
    p.write_text(s, encoding="utf-8")

mixins = Path("src/main/resources/biki-mod.mixins.json")
mixins.write_text(mixins.read_text().replace("JAVA_21", "JAVA_17"))

# setupTransforms has no scale argument before 1.20.5.
if version != "1.20.6":
    rep("mixin/PlayerEntityRendererMixin.java", "MatrixStack;FFFF)V", "MatrixStack;FFF)V")
    rep("mixin/PlayerEntityRendererMixin.java", "float tickDelta, float scale, CallbackInfo ci", "float tickDelta, CallbackInfo ci")

if version != "1.20.6":
    rep("mixin/PlayerLabelMixin.java", "VertexConsumerProvider;IF)V", "VertexConsumerProvider;I)V")

if version == "1.20.1":
    # No SkinTextures record yet: the cape has its own getters.
    (J / "mixin/AbstractClientPlayerMixin.java").write_text('''package gg.biki.mod.mixin;

import gg.biki.mod.BikiModClient;
import gg.biki.mod.PlayerCache;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Swaps in the equipped BIKI cape texture. */
@Mixin(AbstractClientPlayerEntity.class)
public abstract class AbstractClientPlayerMixin {
    private PlayerCache.Item biki$item() {
        if (BikiModClient.players == null) return null;
        PlayerCache.Item cape = BikiModClient.players.first(((AbstractClientPlayerEntity) (Object) this).getUuid(), "capes");
        java.util.UUID id = ((AbstractClientPlayerEntity) (Object) this).getUuid();
        return cape != null && !gg.biki.mod.BikiEmote.hidesCape(id) && (cape.id().equals("bk-cape-nebula") || cape.id().equals("bk-cape-sunset")) ? cape : null;
    }

    @Inject(method = "getCapeTexture", at = @At("HEAD"), cancellable = true)
    private void biki$cape(CallbackInfoReturnable<Identifier> cir) {
        PlayerCache.Item cape = biki$item();
        if (cape != null) cir.setReturnValue(new Identifier("biki_mod", "textures/cape/" + cape.id() + "_" + (System.currentTimeMillis() / 110 % 16) + ".png"));
    }

    @Inject(method = "canRenderCapeTexture", at = @At("HEAD"), cancellable = true)
    private void biki$capeVisible(CallbackInfoReturnable<Boolean> cir) {
        if (biki$item() != null) cir.setReturnValue(true);
    }
}
''', encoding="utf-8")
    # Older screen and inventory signatures.
    rep("BikiRing.java", "InventoryScreen.drawEntity(c, x, y, x + w, y + h, (int) (h / 2.45f), 0.0625f, x + w / 2f + 24, y + h / 2f - 8, mc.player);",
        "c.enableScissor(x, y, x + w, y + h);\n            InventoryScreen.drawEntity(c, x + w / 2, y + h - h / 12, (int) (h / 2.45f), -24f, 8f, mc.player);\n            c.disableScissor();")
    rep("BikiHubScreen.java", "InventoryScreen.drawEntity(c, x, y, x + w, y + h, (int) (h / 2.45f), 0.0625f, mx, my, client.player);",
        "InventoryScreen.drawEntity(c, x + w / 2, y + h - h / 12, (int) (h / 2.45f), x + w / 2f - mx, y + h / 3f - my, client.player);")
    for name in ["BikiHubScreen.java", "BikiWheelScreen.java", "BikiEmotesScreen.java", "BikiTitleScreen.java", "BikiHudEditorScreen.java", "BikiSongScreen.java"]:
        rep(name, "public void renderBackground(DrawContext c, int mx, int my, float delta) {}", "public void renderBackground(DrawContext c) {}")
    rep("BikiHubScreen.java", "mouseScrolled(double mx, double my, double horizontal, double vertical)", "mouseScrolled(double mx, double my, double vertical)")
# Before 1.20.3 the world and server lists are not widgets and are moved another way.
if version in ("1.20.1", "1.20.2"):
    rep("BikiMenus.java", "entries.setX(side);\n        entries.setWidth(screen.width - side);",
        "entries.updateSize(screen.width - side, screen.height, screen instanceof SelectWorldScreen ? 48 : 32, screen.height - 64);\n        entries.setLeftPos(side);")
print("OK port", version)
