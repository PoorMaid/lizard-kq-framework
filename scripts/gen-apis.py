import glob
import re

files = ['app/src/main/java/com/tyxy/kuai/runtime/Api.java']
files += sorted(glob.glob('app/src/main/java/com/tyxy/kuai/runtime/api/*.java'))
names = set()
for one in files:
    src = open(one, encoding='utf-8').read()
    names |= set(re.findall(r'api\.equals\("([^"]+)"\)', src))
dev = open('app/src/main/java/com/tyxy/kuai/runtime/DevApi.java', encoding='utf-8').read()
for n in set(re.findall(r'name\.equals\("([^"]+)"\)', dev)):
    names.add('dev.' + n)
names = sorted(n for n in names if n not in ("null", "undefined"))

head = '''package com.tyxy.kuai.runtime;

public final class Apis {

    private Apis() {
    }

    public static final String[] ALL = new String[]{
'''
lines = ''.join('        "%s",\n' % n for n in names)
tail = '''    };

    public static String suggest(String bad) {
        if (bad == null || bad.length() == 0) {
            return "";
        }
        String best = "";
        int bd = 99;
        for (String n : ALL) {
            int d = dist(bad, n);
            if (d < bd) {
                bd = d;
                best = n;
            }
        }
        return bd <= 3 ? best : "";
    }

    private static int dist(String a, String b) {
        int[] p = new int[b.length() + 1];
        int[] c = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            p[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            c[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                int m = p[j] + 1;
                if (c[j - 1] + 1 < m) {
                    m = c[j - 1] + 1;
                }
                if (p[j - 1] + cost < m) {
                    m = p[j - 1] + cost;
                }
                c[j] = m;
            }
            int[] t = p;
            p = c;
            c = t;
        }
        return p[b.length()];
    }
}
'''
open('app/src/main/java/com/tyxy/kuai/runtime/Apis.java', 'w', encoding='utf-8').write(head + lines + tail)
print('apis=%d' % len(names))
