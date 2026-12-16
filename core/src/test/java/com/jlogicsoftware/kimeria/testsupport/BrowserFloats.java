package com.jlogicsoftware.kimeria.testsupport;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.ListIterator;
import java.util.Set;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.MultiANewArrayInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;

/**
 * Loads the game and libGDX a second time with the web build's arithmetic (#977). TeaVM compiles a Java {@code float} to a JavaScript
 * number, which is a double, and never rounds a sum, a product or a cast back: {@code 1.2f + 0.8f + 0.8f} is 2.8000000715 in the browser and
 * exactly {@code 2.8f} on the desktop. This loader rewrites the compiled classes the same way: every float local, field, parameter and result is a double,
 * while a constant, a parsed number and an element of a {@code float[]} (a Float32Array) keep float precision, as they do in TeaVM 0.15.
 * <p>
 * Only classes named in {@link #WIDENED} are rewritten; the JDK and the few libGDX classes with native code are shared with the test, and a float
 * handed to them is rounded on the way. The rules were read from TeaVM's {@code StatementRenderer} and {@code RenderingContext}; recheck
 * them when the {@code gdx-teavm} version in {@code web/build.gradle.kts} changes.
 */
public final class BrowserFloats extends ClassLoader {
    private static final String[] WIDENED = {"com/jlogicsoftware/", "com/badlogic/"};
    /** Classes with native methods the load needs (a JVM binds a native library to one loader), and this one. None has a scalar float in what the load calls. */
    private static final Set<String> SHARED = Set.of("com/badlogic/gdx/graphics/g2d/Gdx2DPixmap", "com/badlogic/gdx/utils/BufferUtils",
        "com/badlogic/gdx/utils/SharedLibraryLoader", "com/badlogic/gdx/utils/GdxNativesLoader", "com/badlogic/gdx/utils/Os",
        "com/badlogic/gdx/utils/Architecture", "com/badlogic/gdx/utils/Architecture$Bitness", "com/jlogicsoftware/kimeria/testsupport/BrowserFloats");
    private static final String FLOAT = "java/lang/Float", DOUBLE = "java/lang/Double", MATH = "java/lang/Math", CLASS = ".class";
    /** The static methods of Float and Math that have a twin for doubles with the same meaning in the browser. */
    private static final Set<String> TWINS = Set.of("valueOf", "compare", "isNaN", "isInfinite", "isFinite", "max", "min", "sum", "abs", "signum");

    public BrowserFloats() { super(BrowserFloats.class.getClassLoader()); }

    private static boolean widened(String internalName) {
        if (SHARED.contains(internalName)) return false;
        for (String prefix : WIDENED) if (internalName.startsWith(prefix)) return true;
        return false;
    }

    @Override protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        String internal = name.replace('.', '/');
        if (!widened(internal)) return super.loadClass(name, resolve);
        synchronized (getClassLoadingLock(name)) {
            Class<?> loaded = findLoadedClass(name);
            if (loaded == null) {
                byte[] code = widen(bytes(internal));
                loaded = defineClass(name, code, 0, code.length);
            }
            if (resolve) resolveClass(loaded);
            return loaded;
        }
    }

    private static byte[] bytes(String internalName) throws ClassNotFoundException {
        try (InputStream in = BrowserFloats.class.getClassLoader().getResourceAsStream(internalName + CLASS)) {
            if (in == null) throw new ClassNotFoundException(internalName);
            return in.readAllBytes();
        } catch (IOException e) {
            throw new ClassNotFoundException(internalName, e);
        }
    }

    private static byte[] widen(byte[] original) {
        ClassNode c = new ClassNode();
        new ClassReader(original).accept(c, ClassReader.SKIP_FRAMES);
        Set<String> doubles = new HashSet<>();
        for (MethodNode m : c.methods) if (m.desc.equals(desc(m.desc))) doubles.add(m.name + m.desc);
        // append(float) beside append(double): the double one serves both.
        c.methods.removeIf(m -> !m.desc.equals(desc(m.desc)) && doubles.contains(m.name + desc(m.desc)));
        for (FieldNode f : c.fields) {
            f.desc = desc(f.desc);
            if (f.value instanceof Float v) f.value = (double) v;
        }
        if (c.recordComponents != null) c.recordComponents.forEach(r -> r.descriptor = desc(r.descriptor));
        for (MethodNode m : c.methods) new Body(c.name, m).widen();
        ClassWriter out = new ClassWriter(ClassWriter.COMPUTE_FRAMES) {
            @Override protected String getCommonSuperClass(String a, String b) { return commonSuper(a, b); }
        };
        c.accept(out);
        return out.toByteArray();
    }

    private static String commonSuper(String a, String b) {
        try {
            Set<String> above = new HashSet<>();
            for (String s = a; s != null; s = new ClassReader(bytes(s)).getSuperName()) above.add(s);
            for (String s = b; s != null; s = new ClassReader(bytes(s)).getSuperName()) if (above.contains(s)) return s;
        } catch (ClassNotFoundException missing) {
            throw new IllegalStateException(missing);
        }
        return "java/lang/Object";
    }

    // ---- names and descriptors: float is double, Float is Double, float[] stays ----

    private static Type type(Type t) {
        return switch (t.getSort()) {
            case Type.FLOAT -> Type.DOUBLE_TYPE;
            case Type.OBJECT -> Type.getObjectType(name(t.getInternalName()));
            case Type.ARRAY -> t.getElementType().getSort() == Type.FLOAT ? t : Type.getType("[".repeat(t.getDimensions()) + type(t.getElementType()).getDescriptor());
            case Type.METHOD -> Type.getMethodType(desc(t.getDescriptor()));
            default -> t;
        };
    }

    private static String desc(String desc) {
        if (desc.charAt(0) != '(') return type(Type.getType(desc)).getDescriptor();
        Type[] args = Type.getArgumentTypes(desc);
        for (int i = 0; i < args.length; i++) args[i] = type(args[i]);
        return Type.getMethodDescriptor(type(Type.getReturnType(desc)), args);
    }

    private static String name(String internalName) {
        if (internalName.charAt(0) == '[') return type(Type.getType(internalName)).getDescriptor();
        return FLOAT.equals(internalName) ? DOUBLE : internalName;
    }

    private static Object constant(Object value) {
        if (value instanceof Float v) return (double) v;
        if (value instanceof Type t) return type(t);
        if (value instanceof Handle h) {
            if (FLOAT.equals(h.getOwner()) && !TWINS.contains(h.getName())) return h;
            boolean jdk = !widened(h.getOwner()) && !FLOAT.equals(h.getOwner()) && !MATH.equals(h.getOwner());
            return jdk ? h : new Handle(h.getTag(), name(h.getOwner()), h.getName(), desc(h.getDesc()), h.isInterface());
        }
        return value;
    }

    /** One method: every old local slot n becomes two slots, so a float that grows never meets its neighbour. */
    private static final class Body {
        private final String owner;
        private final MethodNode m;
        private final int[] parameterSlots;
        private final int oldParameters, newParameters, spill;

        Body(String owner, MethodNode m) {
            this.owner = owner;
            this.m = m;
            int slot = (m.access & Opcodes.ACC_STATIC) == 0 ? 1 : 0, wide = slot;
            Type[] args = Type.getArgumentTypes(m.desc);
            parameterSlots = new int[slot + 2 * args.length];
            for (Type t : args) {
                parameterSlots[slot] = wide;
                slot += t.getSize();
                wide += type(t).getSize();
            }
            oldParameters = slot;
            newParameters = wide;
            spill = slot(Math.max(m.maxLocals, oldParameters));
        }

        private int slot(int old) { return old < oldParameters ? parameterSlots[old] : newParameters + 2 * (old - oldParameters); }

        void widen() {
            Frame<BasicValue>[] frames = null;
            if (m.instructions.size() > 0) {
                try {
                    frames = new Analyzer<>(new BasicInterpreter()).analyze(owner, m);
                } catch (AnalyzerException e) {
                    throw new IllegalStateException(owner + "." + m.name + m.desc, e);
                }
            }
            m.desc = desc(m.desc);
            m.localVariables = null;
            m.visibleLocalVariableAnnotations = m.invisibleLocalVariableAnnotations = null;
            int i = 0;
            for (ListIterator<AbstractInsnNode> it = m.instructions.iterator(); it.hasNext(); i++) {
                AbstractInsnNode in = it.next();
                if (in.getOpcode() < 0) continue;
                if (frames[i] == null) { it.remove(); continue; }
                InsnList instead = rewrite(in, frames[i]);
                if (instead == null) continue;
                it.remove();
                for (AbstractInsnNode n : instead.toArray()) { instead.remove(n); it.add(n); }
            }
        }

        private static InsnList list(AbstractInsnNode... nodes) {
            InsnList l = new InsnList();
            for (AbstractInsnNode n : nodes) l.add(n);
            return l;
        }

        private static InsnList op(int... opcodes) {
            InsnList l = new InsnList();
            for (int o : opcodes) l.add(new InsnNode(o));
            return l;
        }

        /** What replaces {@code in}; null keeps it (changed in place). */
        private InsnList rewrite(AbstractInsnNode in, Frame<BasicValue> frame) {
            int o = in.getOpcode();
            switch (o) {
                case Opcodes.FCONST_0: return op(Opcodes.DCONST_0);
                case Opcodes.FCONST_1: return op(Opcodes.DCONST_1);
                case Opcodes.FCONST_2: return list(new LdcInsnNode(2d));
                case Opcodes.FADD: return op(Opcodes.DADD);
                case Opcodes.FSUB: return op(Opcodes.DSUB);
                case Opcodes.FMUL: return op(Opcodes.DMUL);
                case Opcodes.FDIV: return op(Opcodes.DDIV);
                case Opcodes.FREM: return op(Opcodes.DREM);
                case Opcodes.FNEG: return op(Opcodes.DNEG);
                case Opcodes.FCMPL: return op(Opcodes.DCMPL);
                case Opcodes.FCMPG: return op(Opcodes.DCMPG);
                case Opcodes.FRETURN: return op(Opcodes.DRETURN);
                case Opcodes.I2F: return op(Opcodes.I2D);
                case Opcodes.L2F: return op(Opcodes.L2D);
                case Opcodes.F2I: return op(Opcodes.D2I);
                case Opcodes.F2L: return op(Opcodes.D2L);
                case Opcodes.F2D, Opcodes.D2F: return new InsnList(); // the browser's cast does nothing
                case Opcodes.FALOAD: return op(Opcodes.FALOAD, Opcodes.F2D);
                case Opcodes.FASTORE: return op(Opcodes.D2F, Opcodes.FASTORE);
                case Opcodes.DUP: return restack(frame, 1, 0);
                case Opcodes.DUP_X1: return restack(frame, 1, 1);
                case Opcodes.DUP_X2: return restack(frame, 1, 2);
                case Opcodes.DUP2: return restack(frame, 2, 0);
                case Opcodes.DUP2_X1: return restack(frame, 2, 1);
                case Opcodes.DUP2_X2: return restack(frame, 2, 2);
                case Opcodes.POP: return pop(frame, 1);
                case Opcodes.POP2: return pop(frame, 2);
                case Opcodes.SWAP: throw new IllegalStateException("SWAP in " + owner + "." + m.name + ": javac does not write it");
                default: break;
            }
            if (in instanceof VarInsnNode v) {
                v.var = slot(v.var);
                if (o == Opcodes.FLOAD) v.setOpcode(Opcodes.DLOAD);
                if (o == Opcodes.FSTORE) v.setOpcode(Opcodes.DSTORE);
            } else if (in instanceof IincInsnNode v) v.var = slot(v.var);
            else if (in instanceof LdcInsnNode l) l.cst = constant(l.cst);
            else if (in instanceof TypeInsnNode t) t.desc = name(t.desc);
            else if (in instanceof MultiANewArrayInsnNode a) a.desc = desc(a.desc);
            else if (in instanceof FieldInsnNode f) {
                if (widened(f.owner) || FLOAT.equals(f.owner)) { f.owner = name(f.owner); f.desc = desc(f.desc); }
                else if ("F".equals(f.desc)) throw new IllegalStateException("A float field of " + f.owner + " in " + owner + "." + m.name);
            } else if (in instanceof InvokeDynamicInsnNode d) {
                if ("java/lang/invoke/StringConcatFactory".equals(d.bsm.getOwner())) return rounded(d, d.desc); // text shows a number at float precision in both
                d.desc = desc(d.desc);
                for (int i = 0; i < d.bsmArgs.length; i++) d.bsmArgs[i] = constant(d.bsmArgs[i]);
            } else if (in instanceof MethodInsnNode call) return call(call);
            return null;
        }

        private InsnList call(MethodInsnNode call) {
            boolean boxed = FLOAT.equals(call.owner), same = call.desc.equals(desc(call.desc));
            if (widened(call.owner)) { call.desc = desc(call.desc); return null; }
            if ("floatValue".equals(call.name)) { // Float, or a Number that may be one
                call.owner = name(call.owner);
                call.name = "doubleValue";
                call.desc = "()D";
                return null;
            }
            if ((boxed || MATH.equals(call.owner)) && TWINS.contains(call.name) && !call.desc.startsWith("(Ljava/lang/String;")
                || boxed && call.getOpcode() != Opcodes.INVOKESTATIC) {
                call.owner = name(call.owner);
                call.desc = desc(call.desc);
                return null;
            }
            if (same) { call.owner = name(call.owner); return null; }
            return rounded(call, call.desc);
        }

        /** A call out of the rewritten classes: its float arguments are rounded, its float result is widened. */
        private InsnList rounded(AbstractInsnNode call, String desc) {
            Type[] args = Type.getArgumentTypes(desc);
            InsnList out = new InsnList();
            int deepest = args.length;
            for (int i = args.length - 1; i >= 0; i--) if (args[i].getSort() == Type.FLOAT) deepest = i;
            for (int i = args.length - 1; i >= deepest; i--) out.add(new VarInsnNode(type(args[i]).getOpcode(Opcodes.ISTORE), spill + 2 * i));
            for (int i = deepest; i < args.length; i++) {
                out.add(new VarInsnNode(type(args[i]).getOpcode(Opcodes.ILOAD), spill + 2 * i));
                if (args[i].getSort() == Type.FLOAT) out.add(new InsnNode(Opcodes.D2F));
            }
            out.add(call.clone(java.util.Map.<LabelNode, LabelNode>of()));
            if (Type.getReturnType(desc).getSort() == Type.FLOAT) out.add(new InsnNode(Opcodes.F2D));
            return out;
        }

        /** The values in the top {@code slots} old stack slots under the first {@code skip} values, topmost first. */
        private static List<BasicValue> top(Frame<BasicValue> frame, int skip, int slots) {
            List<BasicValue> out = new java.util.ArrayList<>();
            for (int at = frame.getStackSize() - 1 - skip; slots > 0; at--) {
                out.add(frame.getStack(at));
                slots -= frame.getStack(at).getSize();
            }
            return out;
        }

        private static boolean anyFloat(List<BasicValue> values) { return values.contains(BasicValue.FLOAT_VALUE); }

        private static InsnList pop(Frame<BasicValue> frame, int slots) {
            List<BasicValue> values = top(frame, 0, slots);
            if (!anyFloat(values)) return null;
            InsnList out = new InsnList();
            for (BasicValue v : values) out.add(new InsnNode(type(v.getType()).getSize() == 2 ? Opcodes.POP2 : Opcodes.POP));
            return out;
        }

        /** A dup of the top {@code copied} slots under the next {@code under} slots, spelled out through locals when a float is among them. */
        private InsnList restack(Frame<BasicValue> frame, int copied, int under) {
            List<BasicValue> copy = top(frame, 0, copied), all = new java.util.ArrayList<>(copy);
            all.addAll(top(frame, copy.size(), under));
            if (!anyFloat(all)) return null;
            InsnList out = new InsnList();
            for (int i = 0; i < all.size(); i++) out.add(move(all, i, Opcodes.ISTORE));
            for (int i = copy.size() - 1; i >= 0; i--) out.add(move(all, i, Opcodes.ILOAD));
            for (int i = all.size() - 1; i >= 0; i--) out.add(move(all, i, Opcodes.ILOAD));
            return out;
        }

        private AbstractInsnNode move(List<BasicValue> values, int i, int opcode) {
            return new VarInsnNode(type(values.get(i).getType()).getOpcode(opcode), spill + 2 * i);
        }
    }
}
