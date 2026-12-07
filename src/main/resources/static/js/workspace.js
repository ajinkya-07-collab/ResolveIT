import { api, resetCsrf } from './api.js';
import { badge, button, card, date, empty, field, icon, link, node, submit, table, titleCase, toast } from './components.js';

const role = document.body.dataset.role;
const admin = role === 'admin';
const engineer = role === 'engineer';
const employee = role === 'employee';
const main = document.querySelector('#main');
const listUrl = admin ? '/api/admin/tickets' : engineer ? '/api/tickets/assigned' : '/api/tickets/my';
const priorities = ['LOW','MEDIUM','HIGH','CRITICAL'];
const statuses = ['OPEN','ASSIGNED','IN_PROGRESS','ON_HOLD','RESOLVED','CLOSED','REOPENED'];
const choices = values => values.map(value => [value,titleCase(value)]);
const charts = [];
let user;
let routeVersion = 0;

const links = [
    ['dashboard','Dashboard','layout-dashboard'],
    ['tickets',admin ? 'All tickets' : engineer ? 'Assigned tickets' : 'My tickets','ticket'],
    ...(employee ? [['create','Create ticket','plus']] : []),
    ...(engineer ? [['completed','Completed tickets','circle-check'],['performance','Performance','chart-no-axes-column']] : []),
    ...(admin ? [['employees','Employees','users'],['engineers','Engineers','headphones'],['categories','Categories','layers'],
        ['reports','Reports','chart-no-axes-column'],['feedback','Feedback','circle-check']] : []),
    ['notifications','Notifications','bell'],['profile','Profile','user-round']
];

function heading(text, sub, action) {
    return node('div','section-head',node('div','',node('h1','page-title',text),sub ? node('p','muted',sub) : null),action);
}

function ticketLink(ticket) { return link(ticket.ticketNumber,'#ticket/' + ticket.id); }

function sla(ticket) {
    const due = new Date(ticket.slaDeadline).getTime();
    if (ticket.resolvedAt) return badge(new Date(ticket.resolvedAt).getTime() <= due ? 'Within SLA' : 'Resolved late');
    const remaining = due - Date.now();
    if (remaining < 0) return badge('Overdue');
    const hours = Math.floor(remaining / 3600000);
    const mins = Math.floor(remaining / 60000) % 60;
    const total = due - new Date(ticket.createdAt).getTime();
    return node('span',remaining <= total / 4 ? 'badge high' : 'badge',hours + 'h ' + mins + 'm left');
}

function ticketTable(items) {
    return table(['Ticket','Title','Status','Priority','SLA','Engineer'],items.map(t => [
        ticketLink(t),t.title,badge(t.status),badge(t.priority),sla(t),t.engineer
    ]));
}

function paging(data, change) {
    const meta = data.page;
    if (meta.totalPages <= 1 && meta.number === 0) return null;
    const back = button('Previous',() => change(meta.number - 1));
    const forward = button('Next',() => change(meta.number + 1));
    back.disabled = meta.number <= 0;
    forward.disabled = meta.number + 1 >= meta.totalPages;
    return node('div','flex gap-3 items-center mt-4',back,node('span','muted','Page ' + (meta.number + 1)),forward);
}

function actionForm(fields, label, action, style = 'primary') {
    return submit(node('form','',...fields,button(label,null,style)),action);
}

async function change(url, method, body, message, redraw = true) {
    await api(url,{method,body});
    toast(message);
    if (redraw) await render();
}

function graph(title, data, type = 'bar') {
    if (!Object.keys(data).length) return card(title,empty());
    const canvas = node('canvas');
    canvas.setAttribute('aria-label',title + ': ' + Object.entries(data).map(([k,v]) => titleCase(k) + ' ' + v).join(', '));
    canvas.setAttribute('role','img');
    const result = card(title,node('div','chart',canvas));
    requestAnimationFrame(() => {
        if (!canvas.isConnected || !window.Chart) return;
        charts.push(new Chart(canvas,{
            type,data:{labels:Object.keys(data).map(titleCase),datasets:[{data:Object.values(data),
                backgroundColor:['#5750d4','#2d87ac','#d3853c','#6a9e75','#bd6094','#7c82ab','#9b7ed0'],
                borderColor:'#5750d4',tension:.25}]},
            options:{maintainAspectRatio:false,plugins:{legend:{display:type === 'doughnut',position:'bottom'}},
                scales:type === 'doughnut' ? {} : {y:{beginAtZero:true,ticks:{precision:0}}}}
        }));
    });
    return result;
}

async function dashboard(mode) {
    const data = await api(mode === 'reports' ? '/api/admin/reports' : '/api/dashboard/' + role);
    const title = mode === 'reports' ? 'Reports and analytics' : mode === 'performance' ? 'Performance' : 'Support dashboard';
    const action = mode === 'reports' ? link('Export CSV','/api/admin/reports/export','button primary')
        : employee ? link('Create ticket','#create','button primary') : null;
    const metrics = node('div','cards',...Object.entries(data.metrics).map(([key,value]) => node('div','card metric',
        node('span','muted',key),node('strong','',String(Number(value.toFixed(1)))))));
    return node('div','',heading(title,mode === 'dashboard' ? 'Welcome, ' + user.fullName + '.' : null,action),metrics,
        node('div','columns',graph('Tickets by status',data.statuses,'doughnut'),
            admin ? graph('Tickets by priority',data.priorities) : card(employee ? 'Recent notifications' : 'Upcoming deadlines',
                employee ? notices(data.notifications,false) : ticketTable(data.upcoming))),
        admin ? node('div','columns',graph('Tickets by category',data.categories),graph('Monthly ticket trends',data.monthly,'line')) : null,
        card('Recent tickets',ticketTable(data.recent)),
        admin ? node('div','columns',card('Engineer workload',table(['Engineer','Active tickets'],
            data.workload.map(w => [w.engineer,String(w.active)]))),card('Recent activity',activityList(data.activity,true))) : null);
}

async function ticketIndex(completed = false) {
    const container = node('div');
    const categoryList = await api('/api/categories');
    const filters = node('form','filters',
        field('Search','search',{max:160}),
        field('Status','status',{choices:[['','Any status'],...choices(completed ? ['RESOLVED','CLOSED'] : statuses)],
            value:completed ? 'RESOLVED' : ''}),
        field('Priority','priority',{choices:[['','Any priority'],...choices(priorities)]}),
        field('Category','categoryId',{choices:[['','Any category'],...categoryList.map(c => [c.id,c.name])]}),
        field('Sort','sort',{choices:[['newest','Newest'],['oldest','Oldest'],['deadline','SLA deadline']]}),
        button('Apply filters',null));
    async function load(page = 0) {
        const filtersParams = Object.entries(Object.fromEntries(new FormData(filters))).filter(([,v]) => v);
        const query = new URLSearchParams([...filtersParams,['page',page]]);
        const data = await api(listUrl + '?' + query);
        container.replaceChildren(ticketTable(data.content));
        const pages = paging(data,load);
        if (pages) container.append(pages);
    }
    submit(filters,() => load());
    await load();
    return node('div','',heading(completed ? 'Completed tickets' : admin ? 'All tickets' : engineer ? 'Assigned tickets' : 'My tickets',
        null,employee ? link('Create ticket','#create','button primary') : null),card(null,filters,container));
}

async function createTicket() {
    const categories = await api('/api/categories');
    return node('div','',heading('Create a ticket','Describe the issue so support can investigate.'),
        card(null,actionForm([
            field('Title','title',{required:true,max:160}),field('Description','description',{required:true,max:4000,multiline:true}),
            field('Category','categoryId',{required:true,choices:[['','Choose category'],...categories.map(c => [c.id,c.name])]}),
            field('Priority','priority',{choices:choices(priorities),value:'MEDIUM'})
        ],'Submit ticket',async data => {
            const ticket = await api('/api/tickets',{method:'POST',body:{...data,categoryId:Number(data.categoryId)}});
            toast('Ticket created.');
            location.hash = 'ticket/' + ticket.id;
        })));
}

function activityList(items, linked = false) {
    if (!items.length) return empty();
    return node('div','',...items.map(item => node('div','line',node('strong','',titleCase(item.action)),
        linked ? link(' · View ticket','#ticket/' + item.ticketId) : null,
        node('p','muted',item.actor + ' · ' + date(item.createdAt)),
        item.newValue ? node('p','',item.oldValue ? item.oldValue + ' → ' + item.newValue : item.newValue) : null,
        item.description ? node('p','preserve',item.description) : null)));
}

async function ticketDetails(id) {
    const url = '/api/tickets/' + id;
    const [ticket,comments,history,rating] = await Promise.all([
        api(url),api(url + '/comments'),api(url + '/activity'),api(url + '/feedback')
    ]);
    const actions = [];
    if (engineer) {
        const next = ['ASSIGNED','ON_HOLD','REOPENED'].includes(ticket.status) ? ['IN_PROGRESS']
            : ticket.status === 'IN_PROGRESS' ? ['ON_HOLD','RESOLVED'] : [];
        if (next.length) actions.push(actionForm([field('Status','status',{choices:choices(next)}),
            field('Progress or resolution notes','notes',{multiline:true,max:4000})],
            'Update status',data => change(url + '/status','PATCH',data,'Status updated.')));
    }
    if (employee && ticket.status === 'RESOLVED') {
        actions.push(button('Confirm and close',async () => {
            if (confirm('Confirm that this issue is resolved and close the ticket?')) {
                await change(url + '/close','PATCH',undefined,'Ticket closed.');
            }
        },'primary'));
        actions.push(actionForm([field('Reopening reason','text',{required:true,max:4000,multiline:true})],
            'Reopen ticket',data => change(url + '/reopen','PATCH',data,'Ticket reopened.'),'secondary'));
    }
    if (admin && !['RESOLVED','CLOSED'].includes(ticket.status)) {
        const base = '/api/admin/tickets/' + id;
        const [first,suggested] = await Promise.all([api('/api/admin/users?role=ENGINEER&size=100'),api(base + '/suggested-engineer')]);
        const engineers = [...first.content];
        for (let page = 1; page < first.page.totalPages; page++) {
            engineers.push(...(await api('/api/admin/users?role=ENGINEER&size=100&page=' + page)).content);
        }
        actions.push(node('p','muted',suggested ? 'Suggested engineer: ' + suggested.fullName : 'No available suggestion.'));
        actions.push(actionForm([field('Engineer','engineerId',{required:true,
            choices:[['','Choose an engineer'],...engineers.filter(u => u.active).map(u => [u.id,u.fullName])],
            value:String(suggested?.id ?? ticket.engineerId ?? '')})],
            'Confirm assignment',data => change(base + '/assign','PATCH',{engineerId:Number(data.engineerId)},'Assignment saved.')));
        actions.push(actionForm([field('Priority','priority',{choices:choices(priorities),value:ticket.priority})],
            'Update priority',data => change(base + '/priority','PATCH',data,'Priority updated.'),'secondary'));
    }
    const commentList = comments.length ? comments.map(c => node('div','line',node('strong','',c.author),
        node('span','muted',' · ' + date(c.createdAt)),node('p','preserve',c.comment))) : [empty('No comments yet.')];
    const commentForm = ticket.status !== 'CLOSED' ? actionForm([field('Comment or information request','text',
        {required:true,multiline:true,max:4000})],'Post comment',data => change(url + '/comments','POST',data,'Comment added.')) : null;
    const feedbackCard = rating ? card('Employee feedback',node('p','',rating.rating + ' / 5 stars'),node('p','preserve',rating.message))
        : employee && ticket.status === 'CLOSED' ? card('Leave feedback',actionForm([
            field('Rating','rating',{choices:[5,4,3,2,1].map(n => [n,n + ' / 5 stars'])}),
            field('Message','message',{multiline:true,max:2000})
        ],'Submit feedback',data => change(url + '/feedback','POST',{...data,rating:Number(data.rating)},'Feedback submitted.'))) : null;
    return node('div','stack',heading(ticket.title,ticket.ticketNumber,link('Back to tickets','#tickets','button secondary')),
        card('Ticket details',node('div','flex gap-2 flex-wrap mb-3',badge(ticket.status),badge(ticket.priority),sla(ticket)),
            node('p','preserve mb-4',ticket.description),
            node('p','muted',ticket.category + ' · Reported by ' + ticket.employee),
            node('p','muted','Assigned to ' + (ticket.engineer || '—') + ' · Created ' + date(ticket.createdAt)),
            node('p','muted','SLA deadline ' + date(ticket.slaDeadline)),
            ticket.resolutionNotes ? node('div','line',node('strong','','Resolution'),node('p','preserve',ticket.resolutionNotes)) : null),
        actions.length ? card('Ticket actions',node('div','stack',...actions)) : null,feedbackCard,
        node('div','columns',card('Comments',node('div','stack',...commentList,commentForm)),
            card('Activity history',activityList(history))));
}

function notices(items, showButtons) {
    if (!items.length) return empty('No notifications yet.');
    return node('div','',...items.map(n => node('div','line',link(n.message,'#ticket/' + n.ticketId),
        node('p','muted',date(n.createdAt) + (n.read ? '' : ' · Unread')),
        showButtons && !n.read ? button('Mark as read',() => change('/api/notifications/' + n.id + '/read','PATCH',undefined,'Marked as read.')) : null)));
}

async function inbox() {
    const items = await api('/api/notifications');
    return node('div','',heading('Notifications',null,
        items.some(item => !item.read) ? button('Mark all as read',() => change('/api/notifications/read-all','PATCH',undefined,'Inbox updated.')) : null),
        card(null,notices(items,true)));
}

async function profile() {
    const account = await api('/api/profile');
    const fields = [field('Full name','fullName',{value:account.fullName,required:true,max:120}),
        field('Department','department',{value:account.department,max:120}),field('Phone','phone',{value:account.phone,max:32})];
    if (engineer) fields.push(field('Specialization','specialization',{value:account.specialization,max:120}),
        field('Available for assignments','available',{type:'checkbox',value:account.available}));
    return node('div','',heading('Profile',account.email),node('div','columns',
        card('Account details',actionForm(fields,'Save profile',async data => {
            user = await api('/api/profile',{method:'PUT',body:{...data,available:engineer ? data.available === 'on' : null}});
            document.querySelector('#account-name').textContent = user.fullName;
            toast('Profile saved.');
        })),
        card('Change password',actionForm([field('Current password','currentPassword',{type:'password',required:true,max:72}),
            field('New password','newPassword',{type:'password',required:true,min:10,max:72})],'Change password',async data => {
            await api('/api/profile/password',{method:'PATCH',body:data});
            location.assign('/login.html');
        }))));
}

async function userIndex(kind) {
    const isEngineer = kind === 'engineers';
    const results = node('div');
    const editor = node('div');
    function edit(account) {
        editor.replaceChildren(card('Edit engineer',actionForm([
            field('Full name','fullName',{required:true,max:120,value:account.fullName}),
            field('Department','department',{max:120,value:account.department}),
            field('Phone','phone',{max:32,value:account.phone}),
            field('Specialization','specialization',{max:120,value:account.specialization}),
            field('Available','available',{type:'checkbox',value:account.available})
        ],'Save changes',async data => {
            await change('/api/admin/engineers/' + account.id,'PUT',{...data,available:data.available === 'on'},'Engineer updated.',false);
            editor.replaceChildren();
            await load();
        })));
        editor.querySelector('input').focus();
    }
    const filter = node('form','filters',field('Search by name or email','search',{max:160}),button('Search',null));
    async function load(page = 0) {
        const search = new FormData(filter).get('search');
        const data = await api('/api/admin/users?' + new URLSearchParams({role:isEngineer ? 'ENGINEER' : 'EMPLOYEE',search,page}));
        results.replaceChildren(table(['Name','Email','Department',...(isEngineer ? ['Specialization','Availability'] : []),'Account','Action'],
            data.content.map(u => [u.fullName,u.email,u.department,...(isEngineer ? [u.specialization,u.available ? 'Available' : 'Unavailable'] : []),
                u.active ? 'Active' : 'Inactive',node('div','flex gap-2 flex-wrap',
                    isEngineer ? button('Edit',() => edit(u)) : null,button(u.active ? 'Deactivate' : 'Activate',async () => {
                    if (u.active && !confirm('Deactivate ' + u.fullName + '?')) return;
                    await change('/api/admin/users/' + u.id + '/status','PATCH',{active:!u.active},'Account updated.',false);
                    await load(page);
                }))])));
        const pagination = paging(data,load);
        if (pagination) results.append(pagination);
    }
    submit(filter,() => load());
    await load();
    const create = isEngineer ? card('Create engineer account',actionForm([
        field('Full name','fullName',{required:true,max:120}),field('Email','email',{type:'email',required:true,max:254}),
        field('Initial password','password',{type:'password',min:10,max:72,required:true}),
        field('Department','department',{max:120}),field('Specialization','specialization',{max:120})
    ],'Create engineer',async (data,form) => {
        await change('/api/admin/engineers','POST',data,'Engineer created.',false);
        form.reset();
        await load();
    })) : null;
    return node('div','stack',heading(isEngineer ? 'Support engineers' : 'Employees'),card(null,filter,results),isEngineer ? editor : null,create);
}

async function categoryIndex() {
    const entries = await api('/api/admin/categories');
    const editor = node('div');
    function edit(category) {
        editor.replaceChildren(card(category ? 'Edit category' : 'New category',actionForm([
            field('Name','name',{required:true,max:120,value:category?.name}),
            field('Description','description',{multiline:true,max:500,value:category?.description})
        ],category ? 'Save changes' : 'Create category',data => change('/api/admin/categories' + (category ? '/' + category.id : ''),
            category ? 'PUT' : 'POST',data,'Category saved.'))));
    }
    edit(null);
    return node('div','stack',heading('Ticket categories',null,button('New category',() => edit(null),'primary')),
        card(null,table(['Category','Description','State','Actions'],entries.map(c => [c.name,c.description,c.active ? 'Active' : 'Inactive',
            node('div','flex gap-2 flex-wrap',button('Edit',() => edit(c)),button(c.active ? 'Deactivate' : 'Activate',async () => {
                if (c.active && !confirm('Deactivate ' + c.name + '?')) return;
                await change('/api/admin/categories/' + c.id + '/status','PATCH',{active:!c.active},'Category updated.');
            }))]))),editor);
}

async function feedbackIndex() {
    const results = node('div');
    async function load(page = 0) {
        const data = await api('/api/admin/feedback?page=' + page);
        results.replaceChildren(table(['Ticket','Rating','Message'],data.content.map(f => [ticketLink({id:f.ticketId,ticketNumber:f.ticketNumber}),
            f.rating + ' / 5 stars',f.message])));
        const pagination = paging(data,load);
        if (pagination) results.append(pagination);
    }
    await load();
    return node('div','',heading('Employee feedback'),card(null,results));
}

const routes = {
    dashboard:() => dashboard('dashboard'), tickets:() => ticketIndex(), ticket:ticketDetails,
    ...(employee ? {create:createTicket} : {}),
    ...(engineer ? {completed:() => ticketIndex(true),performance:() => dashboard('performance')} : {}),
    ...(admin ? {employees:() => userIndex('employees'),engineers:() => userIndex('engineers'),categories:categoryIndex,
        reports:() => dashboard('reports'),feedback:feedbackIndex} : {}),
    notifications:inbox,profile
};

async function render() {
    const version = ++routeVersion;
    charts.splice(0).forEach(chart => chart.destroy());
    const [page,id] = (location.hash.slice(1) || 'dashboard').split('/');
    document.querySelectorAll('nav a').forEach(a => {
        if (a.getAttribute('href') === '#' + (page === 'ticket' ? 'tickets' : page)) a.setAttribute('aria-current','page');
        else a.removeAttribute('aria-current');
    });
    main.replaceChildren(empty('Loading…'));
    try {
        const section = Object.hasOwn(routes,page) ? await routes[page](id) : heading('Page not found',null,link('Dashboard','#dashboard','button'));
        if (version === routeVersion) main.replaceChildren(section);
    } catch (error) {
        if (version === routeVersion) main.replaceChildren(card('Unable to load this page',empty(error.message),button('Retry',render)));
    }
}

async function start() {
    user = await api('/api/auth/me');
    document.querySelector('#account-name').textContent = user.fullName;
    document.querySelector('#account-role').textContent = titleCase(user.role);
    const sidebar = document.querySelector('#sidebar');
    const menu = document.querySelector('#menu');
    menu.onclick = () => menu.setAttribute('aria-expanded',String(sidebar.classList.toggle('open')));
    document.querySelector('nav').append(...links.map(([route,text,name]) => {
        const navigation = link(text,'#' + route);
        navigation.prepend(icon(name));
        navigation.onclick = () => { sidebar.classList.remove('open'); menu.setAttribute('aria-expanded','false'); };
        return navigation;
    }));
    document.querySelector('#logout').onclick = async () => {
        try {
            await api('/api/auth/logout',{method:'POST'});
            resetCsrf();
            location.assign('/');
        } catch (error) { toast(error.message,true); }
    };
    addEventListener('hashchange',render);
    await render();
}
start().catch(error => main.replaceChildren(card('Unable to open workspace',empty(error.message),link('Sign in','/login.html'))));
