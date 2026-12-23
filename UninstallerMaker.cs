using System;
using System.IO;
using System.Diagnostics;
using System.Windows.Forms;
using Microsoft.Win32;

namespace SchoolSystemUninstaller
{
    static class Program
    {
        [STAThread]
        static void Main()
        {
            Application.EnableVisualStyles();
            Application.SetCompatibleTextRenderingDefault(false);

            DialogResult dr = MessageBox.Show(
                "هل أنت متأكد من رغبتك في إلغاء تثبيت نظام إدارة المدرسة بالكامل؟",
                "إلغاء التثبيت - SchoolSystem Uninstaller",
                MessageBoxButtons.YesNo,
                MessageBoxIcon.Question,
                MessageBoxDefaultButton.Button2,
                MessageBoxOptions.RightAlign | MessageBoxOptions.RtlReading
            );

            if (dr != DialogResult.Yes) return;

            try
            {
                // Kill running SchoolSystem processes
                foreach (Process p in Process.GetProcessesByName("SchoolSystem"))
                {
                    try { p.Kill(); } catch {}
                }

                string installPath = AppDomain.CurrentDomain.BaseDirectory.TrimEnd('\\');

                // Delete Desktop Shortcut
                string desktopShortcut = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.Desktop), "نظام إدارة المدرسة.lnk");
                if (File.Exists(desktopShortcut))
                {
                    try { File.Delete(desktopShortcut); } catch {}
                }

                // Delete Start Menu Shortcut
                string startMenuFolder = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.Programs), "SchoolSystem");
                if (Directory.Exists(startMenuFolder))
                {
                    try { Directory.Delete(startMenuFolder, true); } catch {}
                }

                // Remove Registry Uninstall Entry
                try
                {
                    using (RegistryKey key = Registry.CurrentUser.OpenSubKey(@"Software\Microsoft\Windows\CurrentVersion\Uninstall", true))
                    {
                        if (key != null) key.DeleteSubKeyTree("SchoolSystem", false);
                    }
                }
                catch {}

                MessageBox.Show(
                    "تم إلغاء تثبيت نظام إدارة المدرسة وإزالة كافة اختصاراته بنجاح.",
                    "تم إلغاء التثبيت",
                    MessageBoxButtons.OK,
                    MessageBoxIcon.Information,
                    MessageBoxDefaultButton.Button1,
                    MessageBoxOptions.RightAlign | MessageBoxOptions.RtlReading
                );

                // Self-delete batch script to remove installation folder
                string batchScript = Path.Combine(Path.GetTempPath(), "remove_schoolsystem.bat");
                File.WriteAllText(batchScript, "@echo off\r\ntimeout /t 2 /nobreak > nul\r\nrmdir /s /q \"" + installPath + "\"\r\ndel \"%~f0\"\r\n");
                Process.Start(new ProcessStartInfo(batchScript) { CreateNoWindow = true, UseShellExecute = false });
            }
            catch (Exception ex)
            {
                MessageBox.Show("حدث خطأ أثناء إلغاء التثبيت: " + ex.Message, "خطأ", MessageBoxButtons.OK, MessageBoxIcon.Error);
            }
        }
    }
}
