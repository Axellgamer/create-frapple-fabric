package net.galaxihd.create_frapple.infrastructure.config;

import com.zurrtum.create.catnip.config.Builder;

public final class AllConfigs {
   private static CClient client;
   private static CServer server;

   public AllConfigs() {
   }

   public static CClient client() {
      return client;
   }

   public static CServer server() {
      return server;
   }

   public static void register() {
      client = Builder.create(CClient::new, "create_frapple", "client");
      server = Builder.create(CServer::new, "create_frapple", "server");
   }
}
