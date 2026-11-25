package mindustry.web.teavm.compiler;

import org.teavm.model.ClassHolder;
import org.teavm.model.ClassHolderTransformer;
import org.teavm.model.ClassHolderTransformerContext;
import org.teavm.model.ElementModifier;
import org.teavm.model.MethodHolder;
import org.teavm.model.emit.ProgramEmitter;
import org.teavm.vm.spi.TeaVMHost;
import org.teavm.vm.spi.TeaVMPlugin;

/**
 * Compile-time stubs for Arc's JNI {@code native} methods.
 *
 * <p>Arc keeps its JNI declarations (Pixmap's stb_image decoder, freetype, etc.) next to the
 * pure-Java code paths it falls back to when {@code ArcNativesLoader.loaded} is false, which
 * is always the case in the browser. TeaVM still has to translate every reachable method, and
 * a native without a JavaScript implementation is a hard error. This transformer gives each
 * {@code arc.*} native a body that throws {@link UnsupportedOperationException}, so the
 * pure-Java paths compile unchanged and a JNI path that is somehow taken fails loudly at
 * runtime instead of silently.
 *
 * <p>Natives that the browser really does call (Arc's {@code Buffers} copies) are not
 * stubbed here: they have a real Java implementation in the {@code Buffers} substitution.
 * Only {@code arc.*} is touched; TeaVM's own JSO/classlib natives are left to TeaVM.
 */
public final class ArcJniStubPlugin implements TeaVMPlugin{
    @Override public void install(TeaVMHost host){
        host.add(new Transformer());
    }

    private static final class Transformer implements ClassHolderTransformer{
        @Override public void transformClass(ClassHolder cls, ClassHolderTransformerContext context){
            if(!cls.getName().startsWith("arc.")) return;
            for(MethodHolder method : cls.getMethods()){
                if(!method.hasModifier(ElementModifier.NATIVE)) continue;
                method.getModifiers().remove(ElementModifier.NATIVE);
                ProgramEmitter pe = ProgramEmitter.create(method, context.getHierarchy());
                pe.construct(UnsupportedOperationException.class,
                    pe.constant(cls.getName() + "." + method.getName() + ": JNI is unavailable in the browser")).raise();
            }
        }
    }
}
