"use strict";
const $ = s => document.querySelector(s);
const $$ = s => [...document.querySelectorAll(s)];
const safe = value => String(value ?? "").replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
const currency = n => "₹" + Number(n ?? 0).toLocaleString("en-IN");
const initials = name => String(name||"Patient").replace(/^Dr\.\s*/i,"").trim().split(/\s+/).slice(0,2).map(x=>x[0]||"").join("").toUpperCase();
const prettyStatus = s => ({BOOKED:"Booked",COMPLETED:"Completed",CANCELLED:"Cancelled"}[s]||s);
const formatDate = date => new Intl.DateTimeFormat("en-IN",{day:"numeric",month:"short",year:"numeric",timeZone:"UTC"}).format(new Date(date+"T00:00:00Z"));
const todayIST = () => {
    const p=new Intl.DateTimeFormat("en-CA",{timeZone:"Asia/Kolkata",year:"numeric",month:"2-digit",day:"2-digit"}).formatToParts(new Date());
    const get=k=>p.find(x=>x.type===k)?.value;
    return get("year")+"-"+get("month")+"-"+get("day");
};
const maxDate = () => { const d=new Date(todayIST()+"T00:00:00Z"); d.setUTCDate(d.getUTCDate()+60);return d.toISOString().slice(0,10); };
let user=null, doctors=[], patientAppointments=[], adminAppointments=[], adminDoctors=[], adminPatients=[];
let activePage="home", selectedTime="", selectedDoctor="", rescheduleId="", authMode="login", intendedDoctor="", csrf=null, slotRequest=0, editorId="";
let toastTimer;
function toast(message) {const el=$("#toast");el.textContent=message;el.hidden=false;clearTimeout(toastTimer);toastTimer=setTimeout(()=>el.hidden=true,4300);}
function showError(selector,error) {
    const el=$(selector);el.hidden=false;
    const message=typeof error==="string"?error:error.message;
    const fields=typeof error==="object" ? error.fields : null;
    el.innerHTML=safe(message||"Something went wrong.")+(fields&&Object.keys(fields).length
        ? "<ul>"+Object.entries(fields).map(([k,v])=>`<li>${safe(k)}: ${safe(v)}</li>`).join("")+"</ul>":"");
}
function clearError(selector){const el=$(selector);el.hidden=true;el.textContent="";}
async function csrfToken(){const r=await fetch("/api/auth/csrf",{credentials:"same-origin",cache:"no-store"});if(!r.ok)throw Error("Unable to start a secure session.");csrf=await r.json();return csrf;}
async function api(path,{method="GET",body=null,handleAuth=true}={}){
    const headers={Accept:"application/json"};
    if(method!=="GET"){if(!csrf) await csrfToken();headers[csrf.headerName]=csrf.token;}
    if(body!==null)headers["Content-Type"]="application/json";
    let response;
    try{response=await fetch(path,{method,headers,body:body===null?undefined:JSON.stringify(body),credentials:"same-origin",cache:"no-store"});}
    catch{throw Error("Cannot reach the Java server. Check that the application is running.");}
    let data;try{data=await response.json();}catch{data={message:"Unexpected server response. Try again."};}
    if(!response.ok){
      if(response.status===401&&handleAuth&&user){user=null;csrf=null;renderNav();showAuth("login");setTimeout(()=>toast("Session expired. Please sign in again."),0);}
      const error=new Error(data.message||"Request could not be completed.");error.code=data.code;error.fields=data.fieldErrors;error.status=response.status;throw error;
    }
    return data;
}
function renderNav(){
  const items=user?.role==="ADMIN"?[["admin","Dashboard"],["admin-doctors","Doctors"],["admin-patients","Patients"],["home","Home"]]:
    user?[["dashboard","Dashboard"],["book","Book appointment"],["appointments","My appointments"],["home","Doctors"]]:
    [["home","Home"],["book","Book appointment"]];
  $("#nav").innerHTML=items.map(([id,label])=>`<button class="nav-btn ${id===activePage?"active":""}" data-page="${id}">${label}</button>`).join("");
  $("#account-actions").innerHTML=user?`<span class="account-name">${safe(user.name)}</span><button class="button secondary" id="logout-button">Sign out</button>`:
    '<button class="button secondary" data-auth="login">Sign in</button><button class="button primary" data-auth="register">Register</button>';
  $("#logout-button")?.addEventListener("click",logout);
}
function switchPage(page){
  activePage=page;$$(".page").forEach(p=>p.hidden=p.id!==page);renderNav();clearError("#global-error");window.scrollTo(0,0);
}
async function navigate(page,options={}){
  if(["book","dashboard","appointments"].includes(page)&&user?.role!=="PATIENT"){
    if(!user){intendedDoctor=options.doctor||"";showAuth("login");toast("Sign in or register to book your appointment.");return;}
    if(user.role==="ADMIN"){navigate("admin");return;}
  }
  if(page.startsWith("admin")&&user?.role!=="ADMIN"){showAuth("login");return;}
  switchPage(page);
  try{
   switch(page){
    case "home":await loadDoctors();break;
    case "dashboard":await loadPatientAppointments();renderDashboard();break;
    case "book":await setupBooking(options);break;
    case "appointments":await loadPatientAppointments();renderPatientAppointments();break;
    case "admin":await loadAdmin();break;
    case "admin-doctors":await loadAdminDoctors();break;
    case "admin-patients":await loadAdminPatients();break;
   }
  }catch(error){showError("#global-error",error);}
}
function showAuth(mode){authMode=mode;switchPage("auth");$("#login-form").hidden=mode!=="login";$("#register-form").hidden=mode!=="register";$("#login-tab").classList.toggle("active",mode==="login");$("#register-tab").classList.toggle("active",mode==="register");clearError("#login-error");clearError("#register-error");}
document.addEventListener("click",event=>{
 const target=event.target.closest("[data-page],[data-auth]");if(!target)return;
 if(target.dataset.auth)showAuth(target.dataset.auth);
 else if(target.dataset.page)navigate(target.dataset.page);
});
$("#browse-doctors").addEventListener("click",()=>$("#doctors-section").scrollIntoView({behavior:"smooth"}));
async function afterLogin(account){user=account;csrf=null;renderNav();const target=intendedDoctor;intendedDoctor="";if(user.role==="ADMIN")await navigate("admin");else if(target)await navigate("book",{doctor:target});else await navigate("dashboard");}
$("#login-form").addEventListener("submit",async event=>{
 event.preventDefault();clearError("#login-error");const f=event.currentTarget,b=f.querySelector('button[type="submit"]');b.disabled=true;
 try{const values=Object.fromEntries(new FormData(f));const current=await api("/api/auth/login",{method:"POST",body:values,handleAuth:false});f.reset();await afterLogin(current);toast("Signed in successfully.");}
 catch(error){showError("#login-error",error);}finally{b.disabled=false;}
});
$("#register-form").addEventListener("submit",async event=>{
 event.preventDefault();clearError("#register-error");const f=event.currentTarget,b=f.querySelector('button[type="submit"]');b.disabled=true;
 try{
   const values=Object.fromEntries(new FormData(f));values.age=Number(values.age);
   await api("/api/auth/register",{method:"POST",body:values,handleAuth:false});
   const current=await api("/api/auth/login",{method:"POST",body:{email:values.email,password:values.password},handleAuth:false});
   f.reset();await afterLogin(current);toast("Patient account created successfully.");
 }catch(error){showError("#register-error",error);}finally{b.disabled=false;}
});
async function logout(){
 try{await api("/api/auth/logout",{method:"POST",handleAuth:false});user=null;csrf=null;patientAppointments=[];adminAppointments=[];adminDoctors=[];adminPatients=[];selectedTime="";rescheduleId="";editorId="";$("#lookup-result").replaceChildren();$("#appointment-id").value="";["#patient-appointments","#patient-stats","#upcoming","#profile-details","#profile-name","#profile-email","#admin-appointments","#admin-stats","#patient-directory","#admin-doctor-list"].forEach(id=>$(id).replaceChildren());$("#appointment-feedback").hidden=true;$("#appointment-feedback").textContent="";$("#doctor-editor").hidden=true;$("#booking-form").reset();await navigate("home");toast("You have been signed out.");}
 catch(error){toast(error.message);}
}
async function loadDoctors(){doctors=await api("/api/doctors");renderDoctors();}
function doctorCard(d,admin=false){return `<article class="doctor-card"><div class="doctor-top"><div class="avatar" aria-hidden="true">${safe(initials(d.name))}</div><span class="badge ${d.active?"available":"inactive"}">${d.active?"● Available":"Inactive"}</span></div><h3>${safe(d.name)}</h3><div class="specialty">${safe(d.specialty)}</div><p>${safe(d.bio||"Outpatient specialist.")}</p><div class="doctor-meta"><span>${d.experienceYears} years experience</span><b>${currency(d.consultationFee)}</b></div><button class="button ${admin?"secondary":"primary"}" data-${admin?"edit-doctor":"book-doctor"}="${safe(d.id)}">${admin?"Edit profile":"Book appointment →"}</button></article>`;}
function empty(title,message){return `<div class="empty"><span aria-hidden="true">◎</span><h3>${safe(title)}</h3><p>${safe(message)}</p></div>`;}
function renderDoctors(){
 const query=$("#doctor-search").value.trim().toLowerCase();
 const matches=doctors.filter(d=>[d.name,d.specialty].some(x=>x.toLowerCase().includes(query)));
 $("#doctor-cards").innerHTML=matches.length?matches.map(d=>doctorCard(d)).join(""):empty("No doctors found","Try another specialty or search term.");
 $$("[data-book-doctor]").forEach(b=>b.addEventListener("click",()=>navigate("book",{doctor:b.dataset.bookDoctor})));
}
$("#doctor-search").addEventListener("input",renderDoctors);
function upcoming(a){return a.status==="BOOKED"&&Date.parse(a.startAt)>Date.now();}
function appointmentCard(a,admin=false){
 const status=a.status==="BOOKED"&&!upcoming(a)?"past":a.status;
 let actions="";
 if(admin&&a.status==="BOOKED"){
   if(!upcoming(a))actions+=`<button class="button primary small-btn" data-admin-action="COMPLETED" data-id="${safe(a.id)}">Complete</button>`;
   actions+=`<button class="button danger small-btn" data-admin-action="CANCELLED" data-id="${safe(a.id)}">Cancel</button>`;
 }else if(!admin&&upcoming(a)){
   actions=`<button class="button secondary small-btn" data-reschedule="${safe(a.id)}">Reschedule</button><button class="button danger small-btn" data-cancel="${safe(a.id)}">Cancel</button>`;
 }
 return `<article class="appointment-card"><div><span class="badge ${safe(status)}">${safe(status==="past"?"Booked · time passed":prettyStatus(a.status))}</span><h3>${safe(a.doctorName)}</h3><p>${safe(a.specialty)}${admin?" · "+safe(a.patientName):""}</p><span class="app-id">${safe(a.id)}</span>${a.reason?`<p>${safe(a.reason)}</p>`:""}</div><div><div class="time-block">${safe(formatDate(a.date))} · ${safe(a.time)} IST</div><p>30-minute consultation</p><p>Fee: <b>${currency(a.consultationFee)}</b> (pay at hospital)</p></div><div class="actions">${actions||'<span class="small muted">No action available</span>'}</div></article>`;
}
async function loadPatientAppointments(){patientAppointments=await api("/api/appointments");}
function statCards(entries){return entries.map(([label,value])=>`<div class="stat"><span>${safe(label)}</span><b>${safe(value)}</b></div>`).join("");}
function renderDashboard(){
 $("#welcome").textContent="Welcome, "+user.name.split(" ")[0];
 const booked=patientAppointments.filter(upcoming);
 $("#patient-stats").innerHTML=statCards([["Total appointments",patientAppointments.length],["Upcoming",booked.length],["Completed",patientAppointments.filter(a=>a.status==="COMPLETED").length],["Cancelled",patientAppointments.filter(a=>a.status==="CANCELLED").length]]);
 $("#upcoming").innerHTML=booked.length?booked.sort((a,b)=>Date.parse(a.startAt)-Date.parse(b.startAt)).slice(0,3).map(a=>appointmentCard(a)).join(""):empty("No upcoming visits","Book an appointment with a specialist to get started.");
 $("#profile-avatar").textContent=initials(user.name);$("#profile-name").textContent=user.name;$("#profile-email").textContent=user.email;
 $("#profile-details").innerHTML=[["Age",user.age],["Gender",user.gender],["Phone",user.phone]].map(([k,v])=>`<dt>${safe(k)}</dt><dd>${safe(v||"–")}</dd>`).join("");
 bindPatientActions($("#upcoming"));
}
function renderPatientAppointments(){
 const f=$("#patient-filter").value;const rows=patientAppointments.filter(a=>f==="all"||a.status===f);
 $("#patient-appointments").innerHTML=rows.length?rows.map(a=>appointmentCard(a)).join(""):empty("No matching appointments","Your bookings will appear here.");
 bindPatientActions($("#patient-appointments"));
}
$("#patient-filter").addEventListener("change",renderPatientAppointments);
$("#id-lookup").addEventListener("submit",async event=>{
 event.preventDefault();clearError("#lookup-error");$("#lookup-result").textContent="";
 try{const id=$("#appointment-id").value.trim().toUpperCase();const a=await api("/api/appointments/"+encodeURIComponent(id));$("#lookup-result").innerHTML=appointmentCard(a);bindPatientActions($("#lookup-result"));}
 catch(error){showError("#lookup-error",error);}
});
function bindPatientActions(root){
 root.querySelectorAll("[data-reschedule]").forEach(b=>b.addEventListener("click",async()=>{
    try{const appointment=await api("/api/appointments/"+encodeURIComponent(b.dataset.reschedule));await navigate("book",{appointment});}
    catch(error){toast(error.message);}
 }));
 root.querySelectorAll("[data-cancel]").forEach(b=>b.addEventListener("click",async()=>{
    if(!confirm("Cancel this appointment? The slot will become available for others."))return;b.disabled=true;
    try{await api("/api/appointments/"+encodeURIComponent(b.dataset.cancel)+"/cancel",{method:"POST"});await loadPatientAppointments();
      if(activePage==="dashboard")renderDashboard();else renderPatientAppointments();$("#lookup-result").replaceChildren();toast("Appointment cancelled successfully.");
    }catch(error){toast(error.message);b.disabled=false;}
 }));
}
async function setupBooking(options){
 await loadDoctors();rescheduleId=options.appointment?.id||"";
 selectedDoctor=options.appointment?.doctorId||options.doctor||"";
 selectedTime="";$("#booking-form").reset();clearError("#booking-error");
 $("#booking-title").textContent=rescheduleId?"Reschedule appointment":"Book an appointment";
 $("#booking-subtitle").textContent=rescheduleId?"Choose a new doctor or time slot for "+rescheduleId+".":"Choose your specialist and a free 30-minute consultation slot.";
 $("#booking-doctor").innerHTML='<option value="">Select a doctor</option>'+doctors.map(d=>`<option value="${safe(d.id)}">${safe(d.name)} · ${safe(d.specialty)}</option>`).join("");
 $("#booking-doctor").value=selectedDoctor;$("#booking-date").min=todayIST();$("#booking-date").max=maxDate();
 $("#booking-date").value=options.appointment?.date||todayIST();
 $("#reason-row").hidden=!!rescheduleId;$("#reschedule-cancel").hidden=!rescheduleId;
 $("#booking-submit").textContent=rescheduleId?"Confirm reschedule →":"Confirm appointment →";
 await loadSlots();
}
async function loadSlots(){
 let request=++slotRequest;selectedTime="";selectedDoctor=$("#booking-doctor").value;const date=$("#booking-date").value;
 updateSummary();clearError("#booking-error");
 if(!selectedDoctor||!date){$("#slots").innerHTML="<p>Select a doctor and date first.</p>";return;}
 $("#slots").innerHTML="<p>Checking real-time availability…</p>";
 try{
    const result=await api("/api/doctors/"+encodeURIComponent(selectedDoctor)+"/slots?date="+encodeURIComponent(date));
    if(request!==slotRequest)return;
    $("#slots").innerHTML=result.slots.length?result.slots.map(t=>`<button type="button" class="slot" data-slot="${safe(t)}" aria-pressed="false">${safe(t)}</button>`).join(""):"<p>No available slots on this date. Please choose another day.</p>";
    $$(".slot").forEach(b=>b.addEventListener("click",()=>{selectedTime=b.dataset.slot;$$(".slot").forEach(x=>{x.classList.toggle("selected",x===b);x.setAttribute("aria-pressed",String(x===b));});updateSummary();}));
 }catch(error){if(request!==slotRequest)return;$("#slots").innerHTML="<p>Availability could not be loaded.</p>";showError("#booking-error",error);}
}
function updateSummary(){
 const d=doctors.find(x=>x.id===selectedDoctor),date=$("#booking-date").value;
 $("#booking-submit").disabled=!d||!date||!selectedTime;
 $("#summary-details").innerHTML=d?`<dl><dt>Specialist</dt><dd>${safe(d.name)}</dd><dt>Department</dt><dd>${safe(d.specialty)}</dd><dt>Date</dt><dd>${date?safe(formatDate(date)):"Select a date"}</dd><dt>Time</dt><dd>${safe(selectedTime||"Select a slot")}${selectedTime?" IST":""}</dd><dt>Consultation fee</dt><dd>${currency(d.consultationFee)}</dd></dl>`:"Your doctor, time and consultation fee will appear here.";
}
$("#booking-doctor").addEventListener("change",loadSlots);$("#booking-date").addEventListener("change",loadSlots);
$("#reschedule-cancel").addEventListener("click",()=>navigate("appointments"));
$("#booking-form").addEventListener("submit",async event=>{
 event.preventDefault();if(!selectedDoctor||!selectedTime)return;clearError("#booking-error");const button=$("#booking-submit");button.disabled=true;
 const body={doctorId:selectedDoctor,date:$("#booking-date").value,time:selectedTime};
 if(!rescheduleId)body.reason=String(new FormData(event.currentTarget).get("reason")||"");
 try{
   const result=await api(rescheduleId?"/api/appointments/"+encodeURIComponent(rescheduleId)+"/reschedule":"/api/appointments",{method:rescheduleId?"PATCH":"POST",body});
   $("#appointment-feedback").textContent=(rescheduleId?"Appointment rescheduled. ":"Appointment booked successfully. ")+"Your appointment ID: "+result.id;
   $("#appointment-feedback").hidden=false;rescheduleId="";await navigate("appointments");toast("Appointment saved to MongoDB.");
 }catch(error){if(error.code==="DUPLICATE_BOOKING"){await loadSlots();showError("#booking-error",error);}else showError("#booking-error",error);}
 finally{updateSummary();}
});
async function loadAdmin(){
 const [stats,appointments]=await Promise.all([api("/api/admin/dashboard"),api("/api/admin/appointments")]);adminAppointments=appointments;
 $("#admin-stats").innerHTML=statCards([["Registered patients",stats.patients],["Active doctors",stats.activeDoctors],["All appointments",stats.totalAppointments],["Booked",stats.booked],["Today booked",stats.todayBooked],["Completed",stats.completed],["Cancelled",stats.cancelled]]);
 renderAdminAppointments();
}
function renderAdminAppointments(){
 const query=$("#admin-search").value.trim().toLowerCase(),status=$("#admin-status").value;
 const rows=adminAppointments.filter(a=>(status==="all"||a.status===status)&&(!query||[a.id,a.patientName,a.doctorName,a.specialty].some(x=>String(x).toLowerCase().includes(query))));
 $("#admin-appointments").innerHTML=rows.length?rows.map(a=>appointmentCard(a,true)).join(""):empty("No appointments match","Appointments will appear when patients book visits.");
 $$("[data-admin-action]").forEach(b=>b.addEventListener("click",async()=>{
   const status=b.dataset.adminAction;if(!confirm("Mark "+b.dataset.id+" as "+prettyStatus(status).toLowerCase()+"?"))return;
   b.disabled=true;clearError("#admin-error");
   try{await api("/api/admin/appointments/"+encodeURIComponent(b.dataset.id)+"/status",{method:"PATCH",body:{status}});await loadAdmin();toast("Appointment status updated.");}
   catch(error){showError("#admin-error",error);b.disabled=false;}
 }));
}
$("#admin-search").addEventListener("input",renderAdminAppointments);$("#admin-status").addEventListener("change",renderAdminAppointments);
$("#admin-refresh").addEventListener("click",()=>loadAdmin().catch(e=>showError("#admin-error",e)));
async function loadAdminDoctors(){
 adminDoctors=await api("/api/admin/doctors");
 $("#admin-doctor-list").innerHTML=adminDoctors.length?adminDoctors.map(d=>doctorCard(d,true)).join(""):empty("No doctors","Add a specialist to start taking bookings.");
 $$("[data-edit-doctor]").forEach(b=>b.addEventListener("click",()=>editDoctor(adminDoctors.find(d=>d.id===b.dataset.editDoctor))));
}
function editDoctor(d=null){
 editorId=d?.id||"";const form=$("#doctor-editor");form.reset();clearError("#doctor-error");form.hidden=false;$("#doctor-editor-title").textContent=d?"Edit "+d.name:"Add doctor";
 if(d)for(const key of ["name","specialty","experienceYears","consultationFee","bio"])form.elements[key].value=d[key]??"";
 form.elements.active.checked=d?d.active:true;form.scrollIntoView({behavior:"smooth",block:"start"});
}
$("#new-doctor").addEventListener("click",()=>editDoctor());$("#doctor-cancel").addEventListener("click",()=>$("#doctor-editor").hidden=true);
$("#doctor-editor").addEventListener("submit",async event=>{
 event.preventDefault();clearError("#doctor-error");const f=event.currentTarget,b=f.querySelector('button[type="submit"]');b.disabled=true;
 const body=Object.fromEntries(new FormData(f));body.experienceYears=Number(body.experienceYears);body.consultationFee=Number(body.consultationFee);body.active=f.elements.active.checked;
 try{await api(editorId?"/api/admin/doctors/"+encodeURIComponent(editorId):"/api/admin/doctors",{method:editorId?"PUT":"POST",body});f.hidden=true;await loadAdminDoctors();toast("Doctor profile saved.");}
 catch(error){showError("#doctor-error",error);}finally{b.disabled=false;}
});
async function loadAdminPatients(){adminPatients=await api("/api/admin/patients");renderPatientDirectory();}
function renderPatientDirectory(){
 const q=$("#patient-search").value.toLowerCase().trim(),rows=adminPatients.filter(p=>!q||[p.name,p.email,p.phone].some(v=>String(v||"").toLowerCase().includes(q)));
 $("#patient-directory").innerHTML=rows.length?`<table><thead><tr><th>Name</th><th>Email</th><th>Age</th><th>Gender</th><th>Phone</th></tr></thead><tbody>${rows.map(p=>`<tr><td>${safe(p.name)}</td><td>${safe(p.email)}</td><td>${safe(p.age)}</td><td>${safe(p.gender)}</td><td>${safe(p.phone)}</td></tr>`).join("")}</tbody></table>`:empty("No patients found","Registered patients will appear here.");
}
$("#patient-search").addEventListener("input",renderPatientDirectory);
(async()=>{renderNav();try{user=await api("/api/auth/me",{handleAuth:false});await navigate(user.role==="ADMIN"?"admin":"dashboard");}catch(error){if(error.status!==401&&error.status!==403)showError("#global-error",error);await navigate("home");}})();
