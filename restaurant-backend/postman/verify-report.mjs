// Read a single Newman iteration offline. Postman itself only saves generated IDs.
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { STATUS_CODES } from 'node:http';

const [file, folderName] = process.argv.slice(2);
assert(file, 'Usage: node postman/verify-report.mjs report.json [folder-name]');
const { run } = JSON.parse(readFileSync(file, 'utf8'));
const source = new URL('./Restaurant.postman_collection.json', import.meta.url);
const folders = JSON.parse(readFileSync(source, 'utf8')).item
    .filter(folder => !folderName || folder.name === folderName);
assert(folders.length, 'Unknown folder');
assert.equal(run.failures.length, 0, 'Newman reported a request or script failure');
assert.equal(run.executions.length, folders.reduce((n, f) => n + f.item.length, 0), 'Incomplete or repeated run');

const keys = {
    'menu-categories': 'categoryId', 'menu-items': 'itemId', 'dining-tables': 'tableId',
    customers: 'customerId', reservations: 'reservationId'
};
const reasons = {
    'Reject overlapping booking': /overlapping/,
    'Reject cancelled check-in': /cancelled/,
    'Reject five guests at four seats': /capacity/,
    'Reject unknown customer': /Customer not found/,
    'Reject unknown table': /Dining table not found/,
    'Reject maintenance booking': /unavailable/,
    'Duplicate table number': /Table number already exists/,
    'Duplicate reservation code': /Reservation code already exists/,
    'Protect referenced customer': /referenced by reservations/,
    'Protect referenced table': /referenced by reservations/,
    'Malformed JSON': /malformed JSON/
};
const validationFields = {
    'Reject five guests at four seats': ['guestCount'],
    'Missing required fields': ['categoryName', 'active'],
    'Invalid email': ['email'],
    'Invalid phone': ['phone'],
    'Zero item price': ['price'],
    'Negative item price': ['price'],
    'Zero seating capacity': ['seatingCapacity'],
    'Negative seating capacity': ['seatingCapacity'],
    'Invalid reservation interval': ['endTime'],
    'Invalid URL ID': ['id'],
    'Nonpositive URL ID': ['id'],
    'Missing customer ID': ['customer.customerId'],
    'Missing availability parameter': ['guestCount']
};

function checkError(body, response, path, name) {
    assert.equal(body.status, response.code);
    assert.equal(body.error, STATUS_CODES[response.code]);
    assert.equal(body.path, path);
    assert(Number.isFinite(Date.parse(body.timestamp)));
    assert.match(body.message, reasons[name] ?? /\S/);
    assert.doesNotMatch(JSON.stringify(body), /"trace"|"exception"|jdbc:|SQLState|org\.springframework/i);
    for (const field of validationFields[name] ?? []) assert.match(body.validationErrors[field], /\S/);
    if (response.code === 405) {
        const allow = response.header.find(h => h.key.toLowerCase() === 'allow').value;
        assert.match(allow, /\bGET\b/);
        assert.match(allow, /\bPOST\b/);
    }
}

function checkFields(body, sent) {
    for (const [key, value] of Object.entries(sent)) {
        if (typeof value === 'object') checkFields(body[key], value);
        else if (key === 'startTime' || key === 'endTime') assert.equal(body[key].slice(0, 5), value);
        else assert.equal(body[key], value, key);
    }
}

function verify(step, execution, latest) {
    const { request, response } = execution;
    const [, name, status] = step.name.match(/^\d+ (.+) \[(\d+)\]$/);
    assert.equal(execution.item.name, step.name);
    assert.equal(request.method, step.request.method);
    assert.equal(response.code, Number(status));
    const [, resource, id, action] = request.url.path;
    const path = '/' + request.url.path.join('/');
    const key = keys[resource];
    if (id && id !== 'availability' && response.code < 400) {
        assert.equal(Number(id), latest[resource][key], 'Request did not use the newly created ID');
    }
    const raw = Buffer.from(response.stream.data).toString('utf8');
    if (response.code === 204) return assert.equal(raw, '');
    const body = JSON.parse(raw);
    if (response.code >= 400) return checkError(body, response, path, name);

    if (id === 'availability') {
        const present = body.some(row => row.tableId === latest['dining-tables'].tableId);
        const blocked = name === 'Exclude overlapping slot' || name === 'Exclude checked-in table';
        assert.equal(present, !blocked, 'Wrong table availability');
    } else if (request.method === 'GET' && !id) {
        assert.deepEqual(body.find(row => row[key] === latest[resource][key]), latest[resource]);
    } else {
        assert(Number.isInteger(body[key]) && body[key] > 0);
        if (id) assert.equal(body[key], Number(id));
        if (request.body?.raw) checkFields(body, JSON.parse(request.body.raw));
        if (resource === 'menu-items') assert.equal(body.category.categoryId, latest['menu-categories'].categoryId);
        if (resource === 'reservations') {
            const cancelled = action === 'cancel' || name === 'Verify logical cancellation';
            assert.equal(body.status, cancelled ? 'CANCELLED' : action === 'check-in' ? 'CHECKED_IN' : 'CONFIRMED');
            assert.equal(body.customer.customerId, latest.customers.customerId);
            assert.equal(body.diningTable.tableId, latest['dining-tables'].tableId);
            if (id) assert.equal(body.reservationCode, latest.reservations.reservationCode);
            else if (latest.reservations) assert.notEqual(body.reservationId, latest.reservations.reservationId);
        }
        if (response.code === 201) latest[resource] = body;
    }
}

let index = 0;
for (const folder of folders) {
    const latest = {};
    for (const step of folder.item) {
        try {
            verify(step, run.executions[index++], latest);
        } catch (error) {
            console.error('Failed', folder.name, step.name);
            throw error;
        }
    }
    console.log('Passed', folder.name, '(' + folder.item.length + ')');
}
console.log('Verified', index, 'HTTP responses');
