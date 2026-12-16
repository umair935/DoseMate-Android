"""Take Play Store screenshots on an emulator with sample data.

Runs inside the "Store screenshots" workflow. Needs a rootable emulator image
(google_apis) with the debug APK already installed.
"""
import os
import re
import sqlite3
import subprocess
import time
from datetime import datetime, timedelta

PKG = 'com.dosemate.app'
OUT = 'docs/screenshots'
DATA = f'/data/data/{PKG}'


def adb(*args, check=True):
    r = subprocess.run(['adb', *args], capture_output=True, text=True)
    if check and r.returncode != 0:
        raise RuntimeError(f'adb {args}: {r.stderr}')
    return r.stdout.strip()


def sh(cmd):
    return adb('shell', cmd)


def bounds(res_id=None, text=None):
    sh('uiautomator dump /sdcard/ui.xml')
    xml = sh('cat /sdcard/ui.xml')
    for node in re.findall(r'<node [^>]*>', xml):
        if res_id and f'resource-id="{PKG}:id/{res_id}"' not in node:
            continue
        if text and f'text="{text}"' not in node:
            continue
        x1, y1, x2, y2 = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', node).groups())
        return (x1 + x2) // 2, (y1 + y2) // 2
    raise RuntimeError(f'not on screen: {res_id or text}')


def wait_for(res_id=None, text=None, timeout=40):
    end = time.time() + timeout
    while True:
        try:
            return bounds(res_id, text)
        except RuntimeError:
            if time.time() > end:
                print(sh('dumpsys window | grep -E "mCurrentFocus|mFocusedApp"'))
                print(sh('cat /sdcard/ui.xml')[:3000])
                shot('debug')
                raise
            sh('input keyevent 82')
            time.sleep(2)


def tap(res_id=None, text=None):
    x, y = wait_for(res_id, text)
    sh(f'input tap {x} {y}')
    time.sleep(1.5)


def type_into(res_id, value):
    tap(res_id)
    sh(f"input text '{value.replace(' ', '%s')}'")
    time.sleep(0.5)


def shot(name):
    time.sleep(2)
    os.makedirs(OUT, exist_ok=True)
    with open(f'{OUT}/{name}.png', 'wb') as f:
        f.write(subprocess.run(['adb', 'exec-out', 'screencap', '-p'], capture_output=True).stdout)
    print('saved', name)


def ms(dt):
    return int(dt.timestamp() * 1000)


def seed(db_path, user_id, today, now):
    """Five medicines and a week of dose history."""
    meds = [
        # name, dosage, form, times, start offset (days), course days, stock, threshold, colour, notes
        ('Metformin', '500 mg', 'Tablet', ['08:00', '20:00'], -30, 0, 24, 10, 0, 'After meal'),
        ('Amlodipine', '5 mg', 'Tablet', ['09:00'], -30, 0, 4, 5, 2, None),
        ('Amoxicillin', '500 mg', 'Capsule', ['07:30', '14:00', '21:00'], -3, 7, -1, 5, 4, 'Finish the full course'),
        ('Omeprazole', '20 mg', 'Capsule', ['07:00'], -30, 0, 18, 5, 1, 'Before breakfast'),
        ('Vitamin D3', '1000 IU', 'Tablet', ['13:00', '18:32'], -30, 0, 40, 5, 3, None),
    ]
    con = sqlite3.connect(db_path)
    cur = con.cursor()
    for name, dose, form, times, start, days, stock, thr, colour, notes in meds:
        start_day = today + timedelta(days=start)
        end_day = start_day + timedelta(days=days - 1) if days else None
        cur.execute(
            'INSERT INTO medicines (userId,name,dosage,form,times,startDate,endDate,notes,stock,'
            'refillThreshold,colorIndex,active,createdAt) VALUES (?,?,?,?,?,?,?,?,?,?,?,1,?)',
            (user_id, name, dose, form, ','.join(times), ms(start_day),
             ms(end_day) if end_day else 0, notes, stock, thr, colour, ms(start_day)))
        mid = cur.lastrowid
        for back in range(7, -1, -1):
            day = today - timedelta(days=back)
            if day < start_day:
                continue
            for i, t in enumerate(times):
                h, m = map(int, t.split(':'))
                due = day + timedelta(hours=h, minutes=m)
                if due > now - timedelta(minutes=30):
                    continue
                if back == 0 and name == 'Amoxicillin' and t == '14:00':
                    continue  # left open so it shows as missed today
                if (back, i) in ((3, 1), (5, 0)) and name == 'Metformin':
                    continue  # a couple of missed doses earlier in the week
                status = 2 if (back == 2 and name == 'Omeprazole') else 1
                cur.execute(
                    'INSERT INTO dose_logs (medicineId,userId,medicineName,dosage,scheduledTime,status,actionTime)'
                    ' VALUES (?,?,?,?,?,?,?)',
                    (mid, user_id, name, dose, ms(due), status, ms(due + timedelta(minutes=4 + i))))
    con.commit()
    con.execute('PRAGMA wal_checkpoint(TRUNCATE)')
    con.close()


def main():
    os.environ['TZ'] = 'Asia/Karachi'
    time.tzset()
    adb('root')
    time.sleep(3)
    adb('wait-for-device')
    while sh('getprop sys.boot_completed') != '1':
        time.sleep(2)
    sh('wm dismiss-keyguard')
    sh('input keyevent 82')
    sh('settings put global auto_time 0')
    sh('setprop persist.sys.timezone Asia/Karachi')
    sh('cmd alarm set-timezone Asia/Karachi')
    sh('settings put system screen_off_timeout 1800000')
    sh(f'pm grant {PKG} android.permission.POST_NOTIFICATIONS')
    sh(f'appops set {PKG} SCHEDULE_EXACT_ALARM allow')

    day = datetime.now().strftime('%m%d')
    year = datetime.now().strftime('%Y')
    sh(f'date {day}1830{year}.00')
    sh('cmd statusbar collapse')

    # Create the account through the app so the database is set up the normal way.
    print(sh(f'am start -W -n {PKG}/.ui.auth.RegisterActivity'))
    time.sleep(4)
    type_into('etName', 'Ayesha Khan')
    type_into('etEmail', 'ayesha@example.com')
    type_into('etPassword', 'demo12345')
    type_into('etConfirm', 'demo12345')
    sh('input keyevent 4')
    time.sleep(1)
    tap('cbTerms')
    tap('btnRegister')
    time.sleep(4)

    sh(f'am force-stop {PKG}')
    for suffix in ('', '-wal', '-shm'):
        adb('pull', f'{DATA}/databases/dosemate.db{suffix}', f'dosemate.db{suffix}', check=False)
    user_id = sqlite3.connect('dosemate.db').execute('SELECT id FROM users LIMIT 1').fetchone()[0]
    now = datetime.fromtimestamp(int(sh('date +%s')))
    today = now.replace(hour=0, minute=0, second=0, microsecond=0)
    seed('dosemate.db', user_id, today, now)
    owner = sh(f'stat -c %U {DATA}')
    sh(f'rm -f {DATA}/databases/dosemate.db-wal {DATA}/databases/dosemate.db-shm')
    adb('push', 'dosemate.db', f'{DATA}/databases/dosemate.db')
    sh(f'chown {owner}:{owner} {DATA}/databases/dosemate.db')
    sh(f'restorecon {DATA}/databases/dosemate.db')

    # Clean status bar with a fixed clock.
    sh('settings put global sysui_demo_allowed 1')
    demo = 'am broadcast -a com.android.systemui.demo -e command'
    sh(f'{demo} enter')
    sh(f'{demo} clock -e hhmm 1832')
    sh(f'{demo} battery -e level 86 -e plugged false')
    sh(f'{demo} network -e wifi show -e level 4')
    sh(f'{demo} network -e mobile show -e datatype none -e level 4')
    sh(f'{demo} notifications -e visible false')

    # Book the alarms, then wait for the 18:32 reminder.
    sh(f'date {day}1831{year}.30')
    sh(f'am broadcast -a android.intent.action.BOOT_COMPLETED -n {PKG}/.reminder.BootReceiver')
    time.sleep(45)
    sh('cmd statusbar expand-notifications')
    time.sleep(2)
    shot('05-notification')
    sh('cmd statusbar collapse')

    sh(f'am start -W -n {PKG}/.ui.main.MainActivity')
    tap('nav_medicines')
    tap('nav_today')
    wait_for('tvGreeting')
    shot('01-today')
    tap('nav_medicines')
    shot('02-medicines')
    tap('nav_history')
    shot('03-history')
    tap('nav_profile')
    shot('06-profile')
    sh(f'am start -n {PKG}/.ui.medicines.AddEditMedicineActivity --el medicine_id 3')
    time.sleep(3)
    shot('04-edit-medicine')


if __name__ == '__main__':
    main()
