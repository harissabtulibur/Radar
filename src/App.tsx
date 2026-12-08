import {Radar, Smartphone, Terminal, ShieldCheck, Layers} from 'lucide-react';

const projectFiles = [
  'settings.gradle.kts',
  'build.gradle.kts',
  'gradle.properties',
  'gradle/wrapper/gradle-wrapper.properties',
  'app/build.gradle.kts',
  'app/src/main/AndroidManifest.xml',
  'app/src/main/java/com/harissabtulibur/pelacaksinyal/MainActivity.kt',
  'app/src/main/java/com/harissabtulibur/pelacaksinyal/RadarViewModel.kt',
  'app/src/main/java/com/harissabtulibur/pelacaksinyal/OuiLookup.kt',
  'app/src/main/java/com/harissabtulibur/pelacaksinyal/NetworkTools.kt',
  'app/src/main/java/com/harissabtulibur/pelacaksinyal/SecureCredentialStore.kt',
  'app/src/main/java/com/harissabtulibur/pelacaksinyal/RouterAdapters.kt',
  'app/src/main/java/com/harissabtulibur/pelacaksinyal/DeviceRadarComponents.kt',
  'app/src/main/java/com/harissabtulibur/pelacaksinyal/RadarScreen.kt',
  '.github/workflows/build-apk.yml',
];

export default function App() {
  return (
    <div className="min-h-screen bg-[#050914] text-slate-100 px-6 py-10">
      <div className="max-w-3xl mx-auto space-y-6">
        <div className="flex items-center gap-4 border border-slate-800 bg-[#0D1526] rounded-2xl p-6">
          <div className="w-12 h-12 rounded-xl bg-sky-500/15 flex items-center justify-center text-sky-400">
            <Radar className="w-7 h-7" />
          </div>
          <div>
            <h1 className="text-xl font-bold text-white">Pelacak Sinyal Sekitar</h1>
            <p className="text-sm text-slate-400">
              Proyek Android Native (Kotlin & Jetpack Compose Material 3) • Author: harissabtulibur • v1.0.0 (1)
            </p>
          </div>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          <div className="border border-slate-800 bg-[#0D1526] rounded-xl p-4 space-y-2">
            <Smartphone className="w-5 h-5 text-emerald-400" />
            <h2 className="font-semibold text-sm">Radar RF & Wi-Fi Device Radar</h2>
            <p className="text-xs text-slate-400">
              Radar sinyal RF 2D/3D + Wi-Fi Device Radar (Wi-Fi & USB-C Ethernet), Posisi Logis & Kedekatan Sinyal, zoom, serta edit & simpan titik.
            </p>
          </div>
          <div className="border border-slate-800 bg-[#0D1526] rounded-xl p-4 space-y-2">
            <ShieldCheck className="w-5 h-5 text-sky-400" />
            <h2 className="font-semibold text-sm">Router Adapter & Android Keystore</h2>
            <p className="text-xs text-slate-400">
              Mode A Basic Scan & Mode B Login Router (ZTE, Huawei, Fiberhome, TP-Link, MikroTik) dengan sandi terenkripsi Keystore + Ping/Traceroute.
            </p>
          </div>
          <div className="border border-slate-800 bg-[#0D1526] rounded-xl p-4 space-y-2">
            <Terminal className="w-5 h-5 text-amber-400" />
            <h2 className="font-semibold text-sm">GitHub Actions APK</h2>
            <p className="text-xs text-slate-400">
              Siap di-push ke GitHub untuk build otomatis app-debug.apk via Gradle 8.9 & JDK 17.
            </p>
          </div>
        </div>

        <div className="border border-slate-800 bg-[#0D1526] rounded-2xl p-6 space-y-3">
          <div className="flex items-center gap-2 text-sm font-semibold text-sky-400">
            <Layers className="w-4 h-4" />
            <span>Struktur Berkas Proyek Android Tersedia di Workspace</span>
          </div>
          <ul className="grid grid-cols-1 sm:grid-cols-2 gap-2 text-xs font-mono text-slate-300">
            {projectFiles.map((file) => (
              <li key={file} className="bg-[#152238] border border-slate-800 rounded-lg px-3 py-2 truncate">
                {file}
              </li>
            ))}
          </ul>
        </div>
      </div>
    </div>
  );
}
