using System;
using System.IO;
using System.IO.Compression;
using System.Drawing;
using System.Windows.Forms;
using System.Diagnostics;
using Microsoft.Win32;

namespace SchoolSystemInstaller
{
    static class Program
    {
        [STAThread]
        static void Main()
        {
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
        private Button installButton;
        private Button cancelButton;

        public InstallerForm()
        {
            InitializeComponent();
        }

        private void InitializeComponent()
        {
            this.Text = "إعداد تثبيت نظام إدارة المدرسة - SchoolSystem Setup";
            this.Size = new Size(520, 380);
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
                Text = "سيتم تثبيت التطبيق وإعداد الاختصارات الخاصة به على جهازك.",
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
                Size = new Size(360, 26),
                Font = new Font("Segoe UI", 9)
            };

            browseButton = new Button() {
                Text = "تصفح...",
                Location = new Point(390, 116),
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

            progressBar = new ProgressBar() {
                Location = new Point(20, 230),
                Size = new Size(460, 22),
                Visible = false
            };

            installButton = new Button() {
                Text = "تثبيت الآن",
                Location = new Point(360, 280),
                Size = new Size(120, 36),
                BackColor = Color.FromArgb(29, 78, 216),
                ForeColor = Color.White,
                FlatStyle = FlatStyle.Flat,
                Font = new Font("Segoe UI", 10, FontStyle.Bold)
            };
            installButton.FlatAppearance.BorderSize = 0;
            installButton.Click += InstallButton_Click;

            cancelButton = new Button() {
                Text = "إلغاء",
                Location = new Point(230, 280),
                Size = new Size(110, 36),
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
            progressBar.Style = ProgressBarStyle.Marquee;

            try
            {
                await System.Threading.Tasks.Task.Run(() =>
                {
                    if (Directory.Exists(installPath))
                    {
                        Directory.Delete(installPath, true);
                    }
                    Directory.CreateDirectory(installPath);

                    string payloadZip = Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "SchoolSystem_Payload.zip");
                    if (!File.Exists(payloadZip))
                    {
                        payloadZip = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.Desktop), "SchoolSystem_Portable.zip");
                    }

                    if (File.Exists(payloadZip))
                    {
                        ZipFile.ExtractToDirectory(payloadZip, installPath);
                    }
                    else
                    {
                        throw new FileNotFoundException("لم يتم العثور على ملف حزمة التطبيق SchoolSystem_Portable.zip");
                    }

                    // Create Desktop Shortcut
                    if (desktopShortcutCheckBox.Checked)
                    {
                        CreateShortcut(
                            Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.Desktop), "نظام إدارة المدرسة.lnk"),
                            Path.Combine(installPath, "SchoolSystem.exe"),
                            installPath
                        );
                    }

                    // Create Start Menu Shortcuts
                    string startMenuFolder = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.Programs), "SchoolSystem");
                    Directory.CreateDirectory(startMenuFolder);
                    CreateShortcut(
                        Path.Combine(startMenuFolder, "نظام إدارة المدرسة.lnk"),
                        Path.Combine(installPath, "SchoolSystem.exe"),
                        installPath
                    );
                    CreateShortcut(
                        Path.Combine(startMenuFolder, "إلغاء تثبيت نظام إدارة المدرسة.lnk"),
                        Path.Combine(installPath, "Uninstall.exe"),
                        installPath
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
            }
        }

        private void CreateShortcut(string shortcutPath, string targetExePath, string workingDir)
        {
            Type shellType = Type.GetTypeFromProgID("WScript.Shell");
            dynamic shell = Activator.CreateInstance(shellType);
            dynamic shortcut = shell.CreateShortcut(shortcutPath);
            shortcut.TargetPath = targetExePath;
            shortcut.WorkingDirectory = workingDir;
            shortcut.IconLocation = targetExePath + ",0";
            shortcut.Description = "نظام إدارة المدرسة المتكامل";
            shortcut.Save();
        }
    }
}
