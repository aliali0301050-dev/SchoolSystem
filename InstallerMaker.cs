using System;
using System.IO;
using System.IO.Compression;
using System.Drawing;
using System.Windows.Forms;
using System.Diagnostics;
using System.Reflection;
using System.Net;
using System.Threading.Tasks;
using Microsoft.Win32;

namespace SchoolSystemInstaller
{
    static class Program
    {
        [STAThread]
        static void Main()
        {
            ServicePointManager.SecurityProtocol = SecurityProtocolType.Tls12 | SecurityProtocolType.Tls11 | SecurityProtocolType.Tls;
            Application.EnableVisualStyles();
            Application.SetCompatibleTextRenderingDefault(false);
            Application.Run(new InstallerForm());
        }
    }

    public class InstallerForm : Form
    {
        private Label titleLabel;
        private Label descLabel;
        private Label pathLabel;
        private TextBox pathTextBox;
        private Button browseButton;
        private CheckBox desktopShortcutCheckBox;
        private CheckBox launchCheckBox;
        private ProgressBar progressBar;
        private Label statusLabel;
        private Button installButton;
        private Button cancelButton;

        private const string GITHUB_DOWNLOAD_URL = "https://github.com/aliali0301050-dev/SchoolSystem/releases/download/v1.0.0/SchoolSystem_Portable.zip";

        public InstallerForm()
        {
            InitializeComponent();
        }

        private void InitializeComponent()
        {
            this.Text = "إعداد تثبيت نظام إدارة المدرسة - SchoolSystem Setup";
            this.Size = new Size(530, 420);
            this.StartPosition = FormStartPosition.CenterScreen;
            this.FormBorderStyle = FormBorderStyle.FixedDialog;
            this.MaximizeBox = false;
            this.RightToLeft = RightToLeft.Yes;
            this.RightToLeftLayout = true;
            this.BackColor = Color.FromArgb(248, 249, 250);

            try
            {
                string iconPath = Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "app", "src", "main", "resources", "images", "app-icon.ico");
                if (File.Exists(iconPath))
                {
                    this.Icon = new Icon(iconPath);
                }
            }
            catch {}

            titleLabel = new Label() {
                Text = "مرحباً بك في أداة تثبيت نظام إدارة المدرسة",
                Font = new Font("Segoe UI", 12, FontStyle.Bold),
                Location = new Point(20, 20),
                AutoSize = true,
                ForeColor = Color.FromArgb(30, 58, 138)
            };

            descLabel = new Label() {
                Text = "سيتم تثبيت التطبيق وإعداد الاختصارات والتحديثات التلقائية على جهازك.",
                Font = new Font("Segoe UI", 9, FontStyle.Regular),
                Location = new Point(20, 50),
                AutoSize = true,
                ForeColor = Color.FromArgb(75, 85, 99)
            };

            pathLabel = new Label() {
                Text = "مسار التثبيت الموصى به (بعيداً عن ملفات النظام):",
                Font = new Font("Segoe UI", 9, FontStyle.Bold),
                Location = new Point(20, 95),
                AutoSize = true
            };

            string defaultPath = @"C:\SchoolSystem";
            pathTextBox = new TextBox() {
                Text = defaultPath,
                Location = new Point(20, 118),
                Size = new Size(370, 26),
                Font = new Font("Segoe UI", 9)
            };

            browseButton = new Button() {
                Text = "تصفح...",
                Location = new Point(400, 116),
                Size = new Size(90, 28),
                Font = new Font("Segoe UI", 9)
            };
            browseButton.Click += (s, e) => {
                using (FolderBrowserDialog fbd = new FolderBrowserDialog()) {
                    if (fbd.ShowDialog() == DialogResult.OK) {
                        pathTextBox.Text = Path.Combine(fbd.SelectedPath, "SchoolSystem");
                    }
                }
            };

            desktopShortcutCheckBox = new CheckBox() {
                Text = "إنشاء اختصار على سطح المكتب (Desktop Shortcut)",
                Checked = true,
                Location = new Point(20, 160),
                AutoSize = true,
                Font = new Font("Segoe UI", 9)
            };

            launchCheckBox = new CheckBox() {
                Text = "تشغيل التطبيق فور انتهاء التثبيت",
                Checked = true,
                Location = new Point(20, 188),
                AutoSize = true,
                Font = new Font("Segoe UI", 9)
            };

            statusLabel = new Label() {
                Text = "جاهز للتثبيت...",
                Font = new Font("Segoe UI", 8.5f, FontStyle.Italic),
                Location = new Point(20, 222),
                Size = new Size(470, 20),
                ForeColor = Color.FromArgb(100, 116, 139)
            };

            progressBar = new ProgressBar() {
                Location = new Point(20, 245),
                Size = new Size(470, 22),
                Visible = false
            };

            installButton = new Button() {
                Text = "تثبيت الآن",
                Location = new Point(370, 310),
                Size = new Size(120, 38),
                BackColor = Color.FromArgb(29, 78, 216),
                ForeColor = Color.White,
                FlatStyle = FlatStyle.Flat,
                Font = new Font("Segoe UI", 10, FontStyle.Bold)
            };
            installButton.FlatAppearance.BorderSize = 0;
            installButton.Click += InstallButton_Click;

            cancelButton = new Button() {
                Text = "إلغاء",
                Location = new Point(240, 310),
                Size = new Size(110, 38),
                Font = new Font("Segoe UI", 9)
            };
            cancelButton.Click += (s, e) => { this.Close(); };

            this.Controls.Add(titleLabel);
            this.Controls.Add(descLabel);
            this.Controls.Add(pathLabel);
            this.Controls.Add(pathTextBox);
            this.Controls.Add(browseButton);
            this.Controls.Add(desktopShortcutCheckBox);
            this.Controls.Add(launchCheckBox);
            this.Controls.Add(statusLabel);
            this.Controls.Add(progressBar);
            this.Controls.Add(installButton);
            this.Controls.Add(cancelButton);
        }

        private async void InstallButton_Click(object sender, EventArgs e)
        {
            string installPath = pathTextBox.Text.Trim();
            if (string.IsNullOrEmpty(installPath)) return;

            installButton.Enabled = false;
            cancelButton.Enabled = false;
            browseButton.Enabled = false;
            progressBar.Visible = true;
            progressBar.Value = 0;

            try
            {
                string targetZip = Path.Combine(Path.GetTempPath(), "SchoolSystem_InstallPayload.zip");

                // Step 1: Try dynamic embedded resource
                string zipResourceName = null;
                foreach (string resName in Assembly.GetExecutingAssembly().GetManifestResourceNames())
                {
                    if (resName.EndsWith(".zip", StringComparison.OrdinalIgnoreCase) || resName.Contains("Payload") || resName.Contains("Portable"))
                    {
                        zipResourceName = resName;
                        break;
                    }
                }

                bool hasResource = false;
                if (!string.IsNullOrEmpty(zipResourceName))
                {
                    statusLabel.Text = "جاري استخراج حزمة التثبيت المدمجة...";
                    using (Stream resourceStream = Assembly.GetExecutingAssembly().GetManifestResourceStream(zipResourceName))
                    {
                        if (resourceStream != null)
                        {
                            using (FileStream fs = File.Create(targetZip))
                            {
                                resourceStream.CopyTo(fs);
                            }
                            hasResource = true;
                        }
                    }
                }

                // Step 2: Try local file if embedded resource is not found
                if (!hasResource)
                {
                    string localZip = Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "SchoolSystem_Portable.zip");
                    if (!File.Exists(localZip))
                    {
                        localZip = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.Desktop), "SchoolSystem_Portable.zip");
                    }

                    if (File.Exists(localZip))
                    {
                        statusLabel.Text = "جاري استخدام الملف المحمول المحلي...";
                        File.Copy(localZip, targetZip, true);
                        hasResource = true;
                    }
                }

                // Step 3: Download directly from GitHub Release if not found locally or embedded
                if (!hasResource)
                {
                    statusLabel.Text = "جاري تنزيل أحدث حزمة مباشرة من GitHub...";
                    progressBar.Style = ProgressBarStyle.Blocks;

                    try
                    {
                        IProgress<int> progressReport = new Progress<int>(percent => {
                            progressBar.Value = Math.Min(100, Math.Max(0, percent));
                            statusLabel.Text = string.Format("جاري تنزيل حزمة النظام من GitHub ({0}%)...", percent);
                        });

                        await DownloadFromGitHubAsync(GITHUB_DOWNLOAD_URL, targetZip, progressReport);
                        hasResource = File.Exists(targetZip);
                    }
                    catch (Exception dlEx)
                    {
                        DialogResult pickRes = MessageBox.Show(
                            "تعذر الاتصال بـ GitHub لتنزيل حزمة التثبيت تلقائياً (" + dlEx.Message + ").\n\nهل تريد تحديد ملف SchoolSystem_Portable.zip يدوياً من جهازك؟",
                            "تنبيه الاتصال الشبكي",
                            MessageBoxButtons.YesNo,
                            MessageBoxIcon.Warning,
                            MessageBoxDefaultButton.Button1,
                            MessageBoxOptions.RightAlign | MessageBoxOptions.RtlReading
                        );

                        if (pickRes == DialogResult.Yes)
                        {
                            using (OpenFileDialog ofd = new OpenFileDialog() { Filter = "Zip Archives (*.zip)|*.zip", Title = "اختر ملف SchoolSystem_Portable.zip" })
                            {
                                if (ofd.ShowDialog() == DialogResult.OK)
                                {
                                    File.Copy(ofd.FileName, targetZip, true);
                                    hasResource = true;
                                }
                            }
                        }
                    }
                }

                if (!hasResource || !File.Exists(targetZip))
                {
                    throw new FileNotFoundException("لم يتم العثور على حزمة التثبيت المحلية أو تنزيلها من GitHub.");
                }

                // Step 4: Extract payload into destination
                statusLabel.Text = "جاري تثبيت ملفات التطبيق والمكونات...";
                progressBar.Style = ProgressBarStyle.Marquee;

                await Task.Run(() =>
                {
                    // Kill any active SchoolSystem process before overwrite
                    foreach (var proc in Process.GetProcessesByName("SchoolSystem"))
                    {
                        try { proc.Kill(); proc.WaitForExit(2000); } catch {}
                    }

                    if (Directory.Exists(installPath))
                    {
                        try
                        {
                            foreach (var f in Directory.GetFiles(installPath, "*", SearchOption.AllDirectories))
                            {
                                try { File.SetAttributes(f, FileAttributes.Normal); } catch {}
                            }
                            Directory.Delete(installPath, true);
                        }
                        catch {}
                    }
                    Directory.CreateDirectory(installPath);

                    ZipFile.ExtractToDirectory(targetZip, installPath);
                    try { File.Delete(targetZip); } catch {}

                    foreach (var f in Directory.GetFiles(installPath, "*.exe", SearchOption.AllDirectories))
                    {
                        try { File.SetAttributes(f, FileAttributes.Normal); } catch {}
                    }

                    // Create Desktop Shortcut (ASCII safe name for universal Windows compatibility)
                    if (desktopShortcutCheckBox.Checked)
                    {
                        string desktopPath = Environment.GetFolderPath(Environment.SpecialFolder.Desktop);
                        SafeCreateShortcut(
                            Path.Combine(desktopPath, "SchoolSystem.lnk"),
                            Path.Combine(installPath, "SchoolSystem.exe"),
                            installPath,
                            "نظام إدارة المدرسة"
                        );
                    }

                    // Create Start Menu Shortcuts
                    string startMenuFolder = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.Programs), "SchoolSystem");
                    try { Directory.CreateDirectory(startMenuFolder); } catch {}
                    SafeCreateShortcut(
                        Path.Combine(startMenuFolder, "SchoolSystem.lnk"),
                        Path.Combine(installPath, "SchoolSystem.exe"),
                        installPath,
                        "نظام إدارة المدرسة"
                    );
                    SafeCreateShortcut(
                        Path.Combine(startMenuFolder, "Uninstall.lnk"),
                        Path.Combine(installPath, "Uninstall.exe"),
                        installPath,
                        "إلغاء تثبيت نظام إدارة المدرسة"
                    );

                    // Register Control Panel Add/Remove Programs
                    try
                    {
                        using (RegistryKey key = Registry.CurrentUser.CreateSubKey(@"Software\Microsoft\Windows\CurrentVersion\Uninstall\SchoolSystem"))
                        {
                            if (key != null)
                            {
                                key.SetValue("DisplayName", "نظام إدارة المدرسة المتكامل");
                                key.SetValue("ApplicationVersion", "1.0.0");
                                key.SetValue("Publisher", "SchoolSystem");
                                key.SetValue("DisplayIcon", Path.Combine(installPath, "SchoolSystem.exe"));
                                key.SetValue("UninstallString", "\"" + Path.Combine(installPath, "Uninstall.exe") + "\"");
                                key.SetValue("InstallLocation", installPath);
                            }
                        }
                    }
                    catch {}
                });

                progressBar.Style = ProgressBarStyle.Blocks;
                progressBar.Value = 100;
                statusLabel.Text = "تم التثبيت بنجاح!";
                MessageBox.Show("تم تثبيت نظام إدارة المدرسة بنجاح في:\n" + installPath, "نجاح التثبيت", MessageBoxButtons.OK, MessageBoxIcon.Information);

                if (launchCheckBox.Checked)
                {
                    string exePath = Path.Combine(installPath, "SchoolSystem.exe");
                    if (File.Exists(exePath))
                    {
                        Process.Start(new ProcessStartInfo(exePath) { WorkingDirectory = installPath });
                    }
                }

                this.Close();
            }
            catch (Exception ex)
            {
                MessageBox.Show("حدث خطأ أثناء التثبيت: " + ex.Message, "خطأ التثبيت", MessageBoxButtons.OK, MessageBoxIcon.Error);
                installButton.Enabled = true;
                cancelButton.Enabled = true;
                browseButton.Enabled = true;
                progressBar.Visible = false;
                statusLabel.Text = "فشل التثبيت.";
            }
        }

        private async Task DownloadFromGitHubAsync(string url, string destPath, IProgress<int> progress)
        {
            var request = (HttpWebRequest)WebRequest.Create(url);
            request.UserAgent = "SchoolSystem-Setup/1.0";
            request.AllowAutoRedirect = true;
            request.Timeout = 15000;

            using (var response = (HttpWebResponse)await request.GetResponseAsync())
            using (var responseStream = response.GetResponseStream())
            using (var fileStream = new FileStream(destPath, FileMode.Create, FileAccess.Write, FileShare.None))
            {
                long totalBytes = response.ContentLength;
                byte[] buffer = new byte[16384];
                long totalRead = 0;
                int bytesRead;

                while ((bytesRead = await responseStream.ReadAsync(buffer, 0, buffer.Length)) > 0)
                {
                    await fileStream.WriteAsync(buffer, 0, bytesRead);
                    totalRead += bytesRead;
                    if (totalBytes > 0)
                    {
                        int percent = (int)((totalRead * 100) / totalBytes);
                        if (progress != null) progress.Report(percent);
                    }
                }
            }
        }

        private void SafeCreateShortcut(string shortcutPath, string targetExePath, string workingDir, string description = "")
        {
            try
            {
                Type shellType = Type.GetTypeFromProgID("WScript.Shell");
                if (shellType == null) return;
                dynamic shell = Activator.CreateInstance(shellType);
                dynamic shortcut = shell.CreateShortcut(shortcutPath);
                shortcut.TargetPath = targetExePath;
                shortcut.WorkingDirectory = workingDir;
                shortcut.IconLocation = targetExePath + ",0";
                if (!string.IsNullOrEmpty(description))
                {
                    shortcut.Description = description;
                }
                shortcut.Save();
            }
            catch {}
        }
    }
}
