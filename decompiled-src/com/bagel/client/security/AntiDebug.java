package com.bagel.client.security;

import java.lang.management.ManagementFactory;
import java.util.List;

public final class AntiDebug {
   private AntiDebug() {
   }

   public static boolean detect() {
      String reason = detectInternal();
      if (reason != null) {
         TamperAlert.report("anti_debug", reason);
         return true;
      } else {
         return false;
      }
   }

   private static String detectInternal() {
      try {
         for (String string : ManagementFactory.getRuntimeMXBean().getInputArguments()) {
            String lower = string.toLowerCase();
            if (!lower.contains("-xrunjdwp") && !lower.contains("jdwp=")) {
               if (!lower.contains("-javaagent:") && !lower.contains("-agentpath:") && !lower.contains("-agentlib:")) {
                  if (lower.contains("-xdebug")) {
                     return "Legacy -Xdebug flag detected: " + string;
                  }

                  if (!lower.contains("byteman") && !lower.contains("aspectj") && !lower.contains("jvmti_monitor")) {
                     continue;
                  }

                  return "RE tool agent detected: " + string;
               }

               return "JVMTI agent detected: " + string;
            }

            return "JDI debug agent detected: " + string;
         }

         for (String envVar : new String[]{"JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS", "JDK_JAVA_OPTIONS"}) {
            String value = System.getenv(envVar);
            String lower;
            if (value != null
               && !value.isEmpty()
               && ((lower = value.toLowerCase()).contains("jdwp") || lower.contains("javaagent") || lower.contains("byteman"))) {
               return "RE agent injected via " + envVar + ": " + value;
            }
         }

         for (String cls : new String[]{
            "org.jboss.byteman.agent.Main", "org.aspectj.weaver.tools.PointcutDesignatorHandler", "com.sun.tools.jdi.VirtualMachineManagerImpl"
         }) {
            try {
               Class.forName(cls, false, AntiDebug.class.getClassLoader());
               return "RE tool class on classpath: " + cls;
            } catch (ClassNotFoundException var9) {
            }
         }

         return null;
      } catch (Exception e) {
         return null;
      }
   }

   public static String getJvmArgs() {
      try {
         List<String> args = ManagementFactory.getRuntimeMXBean().getInputArguments();
         return String.join(" ", args);
      } catch (Exception e) {
         return "(unknown)";
      }
   }
}
