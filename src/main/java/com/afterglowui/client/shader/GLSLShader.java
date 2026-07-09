package com.afterglowui.client.shader;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;

import java.io.BufferedReader;
import java.io.InputStreamReader;

public class GLSLShader {
    private int programId = -1;

    public void init(String vshPath, String fshPath) {
        int vsh = loadAndCompileShader(vshPath, GL20.GL_VERTEX_SHADER);
        int fsh = loadAndCompileShader(fshPath, GL20.GL_FRAGMENT_SHADER);
        
        if (vsh != 0 && fsh != 0) {
            programId = GL20.glCreateProgram();
            GL20.glAttachShader(programId, vsh);
            GL20.glAttachShader(programId, fsh);
            GL20.glLinkProgram(programId);
            
            if (GL20.glGetProgrami(programId, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
                System.err.println("Shader program link failed: " + GL20.glGetProgramInfoLog(programId, 1024));
                GL20.glDeleteProgram(programId);
                programId = -1;
            }
            GL20.glDeleteShader(vsh);
            GL20.glDeleteShader(fsh);
        } else {
            if (vsh != 0) GL20.glDeleteShader(vsh);
            if (fsh != 0) GL20.glDeleteShader(fsh);
        }
    }

    public void bind() {
        if (programId != -1) {
            GL20.glUseProgram(programId);
        }
    }

    public void unbind() {
        GL20.glUseProgram(0);
    }

    public void delete() {
        if (programId != -1) {
            GL20.glDeleteProgram(programId);
            programId = -1;
        }
    }

    public int getUniformLocation(String name) {
        return programId == -1 ? -1 : GL20.glGetUniformLocation(programId, name);
    }

    public boolean isLoaded() {
        return programId != -1;
    }

    public void setUniform1f(String name, float value) {
        int loc = getUniformLocation(name);
        if (loc != -1) {
            GL20.glUniform1f(loc, value);
        }
    }

    public void setUniform2f(String name, float x, float y) {
        int loc = getUniformLocation(name);
        if (loc != -1) {
            GL20.glUniform2f(loc, x, y);
        }
    }

    public void setUniform4f(String name, float x, float y, float z, float w) {
        int loc = getUniformLocation(name);
        if (loc != -1) {
            GL20.glUniform4f(loc, x, y, z, w);
        }
    }

    public void setUniform1i(String name, int value) {
        int loc = getUniformLocation(name);
        if (loc != -1) {
            GL20.glUniform1i(loc, value);
        }
    }

    private int loadAndCompileShader(String path, int type) {
        try {
            java.io.InputStream stream = Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation(path)).getInputStream();
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream, "UTF-8"));
            StringBuilder code = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                code.append(line).append("\n");
            }
            reader.close();
            
            int id = GL20.glCreateShader(type);
            GL20.glShaderSource(id, code.toString());
            GL20.glCompileShader(id);
            
            if (GL20.glGetShaderi(id, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
                System.err.println("Shader compilation failed: " + GL20.glGetShaderInfoLog(id, 1024));
                return 0;
            }
            return id;
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    public static void drawFullscreenQuad() {
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0.0F, 0.0F); GL11.glVertex2f(-1.0F, -1.0F);
        GL11.glTexCoord2f(1.0F, 0.0F); GL11.glVertex2f( 1.0F, -1.0F);
        GL11.glTexCoord2f(1.0F, 1.0F); GL11.glVertex2f( 1.0F,  1.0F);
        GL11.glTexCoord2f(0.0F, 1.0F); GL11.glVertex2f(-1.0F,  1.0F);
        GL11.glEnd();
    }
}

