#!/usr/bin/env python3
"""HTTP integration tests for the running application. Use only a dedicated demo DB.
Usage: python scripts/smoke_test.py [base_url]
Set TEST_ADMIN_EMAIL and TEST_ADMIN_PASSWORD to your configured test admin.
Creates synthetic test patients and appointments; does not use or delete real records.
"""
import concurrent.futures
import datetime as dt
import http.cookiejar
import json
import os
import sys
import urllib.error
import urllib.parse
import urllib.request
import uuid

BASE = (sys.argv[1] if len(sys.argv) > 1 else "http://127.0.0.1:8080").rstrip("/")
ADMIN_EMAIL = os.environ.get("TEST_ADMIN_EMAIL", "admin@hospital.local")
ADMIN_PASSWORD = os.environ.get("TEST_ADMIN_PASSWORD", "ChangeThisLocalDemo123!")
SUFFIX = uuid.uuid4().hex[:10]
PATIENT_PASSWORD = "TestingPatient123!"

class Client:
    def __init__(self):
        self.opener=urllib.request.build_opener(urllib.request.ProxyHandler({}),
            urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
        self.csrf=None

    def request(self, path, method="GET", data=None, expected=200, csrf=True):
        headers={"Accept":"application/json" if path.startswith("/api/") else "*/*"}
        if method!="GET" and csrf:
            if not self.csrf: self.csrf=self.request("/api/auth/csrf")
            headers[self.csrf["headerName"]]=self.csrf["token"]
        payload=None if data is None else json.dumps(data).encode()
        if payload is not None: headers["Content-Type"]="application/json"
        req=urllib.request.Request(BASE+path,data=payload,method=method,headers=headers)
        try:
            with self.opener.open(req,timeout=15) as response:
                status=response.status;raw=response.read()
                result=json.loads(raw) if response.headers.get("Content-Type","").startswith("application/json") else raw
        except urllib.error.HTTPError as e:
            status=e.code;raw=e.read()
            try: result=json.loads(raw)
            except json.JSONDecodeError: result=raw.decode(errors="replace")
        assert status==expected, f"{method} {path}: expected {expected}, received {status}: {result}"
        return result

    def login(self,email,password):
        user=self.request("/api/auth/login","POST",{"email":email,"password":password})
        self.csrf=None
        return user

def synthetic(n):
    return {"name":f"Test Patient {n}","age":23,"gender":"Prefer not to say",
            "phone":"9999999999","email":f"test-{SUFFIX}-{n}@example.test","password":PATIENT_PASSWORD}

def weekday():
    day=dt.datetime.now(dt.timezone(dt.timedelta(hours=5,minutes=30))).date()+dt.timedelta(days=2)
    while day.weekday()==6: day+=dt.timedelta(days=1)
    return day.isoformat()

def free_time(client,doctor,date,exclude=()):
    slots=client.request(f"/api/doctors/{doctor}/slots?date={date}")["slots"]
    return next(t for t in slots if t not in exclude)

def check(error, code):
    assert error["code"]==code,error
    assert error["message"],error

def main():
    public,p1,p2,p3,admin=Client(),Client(),Client(),Client(),Client()
    assert b"CarePoint" in public.request("/")
    assert b"loadDoctors" in public.request("/app.js")
    doctors=public.request("/api/doctors")
    assert len(doctors)>=2, "Seed or add at least two doctors before testing."
    d1,d2=doctors[:2]
    denied=public.request("/api/appointments",expected=401)
    check(denied,"UNAUTHENTICATED")
    public.request("/api/auth/register","POST",synthetic(1),expected=403,csrf=False)
    bad=public.request("/api/auth/register","POST",{**synthetic(1),"age":0},expected=400)
    check(bad,"VALIDATION_ERROR")
    for index,client in enumerate((p1,p2,p3),start=1):
        user=client.request("/api/auth/register","POST",synthetic(index),expected=201)
        assert user["role"]=="PATIENT" and "passwordHash" not in user
        assert client.login(synthetic(index)["email"],PATIENT_PASSWORD)["role"]=="PATIENT"
    check(public.request("/api/auth/register","POST",synthetic(1),expected=409),"EMAIL_ALREADY_REGISTERED")
    check(public.request("/api/auth/login","POST",{"email":synthetic(1)["email"],"password":"WrongPassword1"},expected=401),"INVALID_CREDENTIALS")
    check(p1.request("/api/admin/dashboard",expected=403),"FORBIDDEN")
    assert p1.request("/api/auth/me")["email"]==synthetic(1)["email"]
    assert admin.login(ADMIN_EMAIL,ADMIN_PASSWORD)["role"]=="ADMIN"
    before=admin.request("/api/admin/dashboard")
    day=weekday()
    t1=free_time(public,d1["id"],day)
    t2=free_time(public,d2["id"],day,(t1,))
    body={"doctorId":d1["id"],"date":day,"time":t1,"reason":"Synthetic automated test only"}
    a=p1.request("/api/appointments","POST",body,expected=201)
    assert a["id"].startswith("APT-") and a["status"]=="BOOKED" and a["time"]==t1
    assert a["consultationFee"]==d1["consultationFee"]
    check(p2.request("/api/appointments","POST",body,expected=409),"DUPLICATE_BOOKING")
    same_patient={**body,"doctorId":d2["id"]}
    check(p1.request("/api/appointments","POST",same_patient,expected=409),"DUPLICATE_BOOKING")
    assert t1 not in public.request(f"/api/doctors/{d1['id']}/slots?date={day}")["slots"]
    check(p1.request("/api/appointments/not-a-valid-id",expected=400),"INVALID_APPOINTMENT_ID")
    missing="APT-"+uuid.uuid4().hex[:12].upper()
    check(p1.request("/api/appointments/"+missing,expected=404),"APPOINTMENT_NOT_FOUND")
    check(p2.request("/api/appointments/"+a["id"],expected=404),"APPOINTMENT_NOT_FOUND")
    yesterday=(dt.date.fromisoformat(day)-dt.timedelta(days=10)).isoformat()
    check(p1.request("/api/appointments","POST",{**body,"date":yesterday},expected=400),"PAST_APPOINTMENT")
    check(p1.request("/api/appointments","POST",{**body,"time":"13:00"},expected=400),"INVALID_SLOT")
    updated=p1.request("/api/appointments/"+a["id"]+"/reschedule","PATCH",{"doctorId":d2["id"],"date":day,"time":t2})
    assert updated["id"]==a["id"] and updated["doctorId"]==d2["id"] and updated["time"]==t2
    assert t1 in public.request(f"/api/doctors/{d1['id']}/slots?date={day}")["slots"]
    check(admin.request("/api/admin/appointments/"+a["id"]+"/status","PATCH",{"status":"COMPLETED"},expected=400),"APPOINTMENT_NOT_STARTED")
    # Truly competing requests: two independently authenticated patients attempt the same available slot.
    def compete(client):
        try: return client.request("/api/appointments","POST",body,expected=201)
        except AssertionError as exc:
            if "received 409" in str(exc) and "DUPLICATE_BOOKING" in str(exc): return None
            raise
    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
        results=list(pool.map(compete,[p2,p3]))
    assert sum(x is not None for x in results)==1,results
    winner=next(x for x in results if x)
    blocked=p1.request("/api/appointments/"+a["id"]+"/reschedule","PATCH",{"doctorId":d1["id"],"date":day,"time":t1},expected=409)
    check(blocked,"DUPLICATE_BOOKING")
    assert p1.request("/api/appointments/"+a["id"])["doctorId"]==d2["id"]
    cancelled=p1.request("/api/appointments/"+a["id"]+"/cancel","POST")
    assert cancelled["status"]=="CANCELLED"
    assert t2 in public.request(f"/api/doctors/{d2['id']}/slots?date={day}")["slots"]
    admin.request("/api/admin/appointments/"+winner["id"]+"/status","PATCH",{"status":"CANCELLED"})
    assert t1 in public.request(f"/api/doctors/{d1['id']}/slots?date={day}")["slots"]
    reused=p3.request("/api/appointments","POST",body,expected=201)
    assert reused["id"]!=winner["id"]
    p3.request("/api/appointments/"+reused["id"]+"/cancel","POST")
    assert any(x["id"]==a["id"] for x in p1.request("/api/appointments"))
    after=admin.request("/api/admin/dashboard")
    assert after["patients"]>=before["patients"] and after["totalAppointments"]>=before["totalAppointments"]+3
    assert any(p["email"]==synthetic(1)["email"] for p in admin.request("/api/admin/patients"))
    doctor=admin.request("/api/admin/doctors","POST",{"name":"Dr. Test "+SUFFIX,"specialty":"Test Specialty","experienceYears":3,"consultationFee":200,"bio":"Synthetic test","active":True},expected=201)
    revised=admin.request("/api/admin/doctors/"+doctor["id"],"PUT",{"name":doctor["name"],"specialty":doctor["specialty"],"experienceYears":4,"consultationFee":250,"bio":"Synthetic test","active":False})
    assert revised["active"] is False and revised["consultationFee"]==250
    assert all(d["id"]!=doctor["id"] for d in public.request("/api/doctors"))
    p1.request("/api/auth/logout","POST")
    p1.csrf=None
    p1.request("/api/auth/me",expected=401)
    print("PASS: real HTTP integration, authentication, CSRF, registration, duplicate email, authorization, booking, doctor & patient conflicts, concurrent booking, invalid/missing IDs, ownership, past/invalid slot, reschedule atomicity, cancellation and slot reuse, admin stats/doctor management, logout")
    print("PERSISTENCE_ID="+a["id"])
    print("PERSISTENCE_EMAIL="+synthetic(1)["email"])

if __name__=="__main__":main()
