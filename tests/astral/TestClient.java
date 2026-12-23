import arc.backend.sdl.*;
public class TestClient extends mindustry.ClientLauncher{
 public static void main(String[] args){
  SdlConfig c=new SdlConfig();
  c.vSyncEnabled=false;c.disableAudio=!"rail-audio".equals(System.getProperty("tankPreview"));c.width=1152;c.height=648;
  new SdlApplication(new TestClient(),c);
 }
}
