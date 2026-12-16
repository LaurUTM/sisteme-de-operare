'use strict';
const http = require('node:http');
const profile = {name:'Student',headline:'Construiesc<br><span>idei digitale.</span>',summary:'Student la informatică, pasionat de sisteme de operare, dezvoltare web și tehnologii cloud.',email:'student@example.com',imageAlt:'Ilustrație geometrică de profil, servită din containerul de imagini'};
const server = http.createServer((req,res)=>{
  if(req.url==='/health'){res.writeHead(200,{'content-type':'text/plain'});return res.end('ok');}
  if(req.url==='/profile'){res.writeHead(200,{'content-type':'application/json; charset=utf-8','cache-control':'no-store'});return res.end(JSON.stringify(profile));}
  res.writeHead(404,{'content-type':'text/plain'});res.end('Not found');
});
server.listen(3000,'0.0.0.0',()=>console.log('Profile API listening on :3000'));
process.on('SIGTERM',()=>server.close(()=>process.exit(0)));
