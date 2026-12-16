Option Explicit
Dim fso, shell, folder, result, command
Set fso = CreateObject("Scripting.FileSystemObject")
Set shell = CreateObject("WScript.Shell")
folder = fso.GetParentFolderName(WScript.ScriptFullName)
shell.CurrentDirectory = folder

' Compilează în fereastră ascunsă, fără a deschide terminalul.
result = shell.Run("cmd.exe /c compile.bat", 0, True)
If result <> 0 Then
    MsgBox "Compilarea nu a reușit. Verifică dacă JDK-ul este instalat și javac este în PATH.", vbExclamation, "Sarcina 18"
    WScript.Quit result
End If

On Error Resume Next
command = "javaw.exe -Dfile.encoding=UTF-8 -cp out lab5.BatterySaverMonitor"
shell.Run command, 0, False
If Err.Number <> 0 Then
    MsgBox "Nu am putut porni Java. Instalează un JDK și verifică PATH.", vbExclamation, "Sarcina 18"
End If
