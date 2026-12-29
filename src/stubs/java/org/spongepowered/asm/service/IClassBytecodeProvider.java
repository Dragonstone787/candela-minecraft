package org.spongepowered.asm.service;

import java.io.IOException;
import org.objectweb.asm.tree.ClassNode;

public interface IClassBytecodeProvider {
    ClassNode getClassNode(String name) throws ClassNotFoundException, IOException;
}
