import subprocess,json,sys
p=subprocess.Popen(['./gradlew','--quiet','--console=plain',':desktopApp:hotMcpServer'],stdin=subprocess.PIPE,stdout=subprocess.PIPE,stderr=open('/tmp/ledger-mcp.log','a'))
def call(i,method,params):
 data=json.dumps({'jsonrpc':'2.0','id':i,'method':method,'params':params}).encode();p.stdin.write(data+b'\n');p.stdin.flush()
 while True:
  line=p.stdout.readline()
  if not line: raise RuntimeError('MCP ended')
  try:
   if line.lower().startswith(b'content-length:'):
    n=int(line.split(b':')[1]);p.stdout.readline();line=p.stdout.read(n)
   r=json.loads(line)
  except: continue
  if r.get('id')==i:return r
call(1,'initialize',{'protocolVersion':'2024-11-05','capabilities':{},'clientInfo':{'name':'ledger-validation','version':'1'}})
data=json.dumps({'jsonrpc':'2.0','method':'notifications/initialized'}).encode();p.stdin.write(data+b'\n');p.stdin.flush()
if len(sys.argv)>1 and sys.argv[1]=='interactive':
 print('MCP ready',flush=True)
 for line in sys.stdin:
  req=json.loads(line); print(json.dumps(call(3,'tools/call',req)),flush=True)
else:
 print(json.dumps(call(2,'tools/list',{}) if len(sys.argv)<2 else call(2,'tools/call',{'name':sys.argv[1],'arguments':json.loads(sys.argv[2]) if len(sys.argv)>2 else {}})))
p.terminate()
