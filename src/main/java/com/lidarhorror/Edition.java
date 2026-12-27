package com.lidarhorror;

public class Edition {
   public static final boolean ENTITY = !present("com.lidarhorror.WithoutEntity");

   private static boolean present(String name) {
      try {
         Class.forName(name, false, Edition.class.getClassLoader());
         return true;
      } catch (ClassNotFoundException var2) {
         return false;
      }
   }
}
