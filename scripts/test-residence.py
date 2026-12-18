# 用新建的演示测试库执行。会新增账号、变更住宿和临时修改角色。
import sys, uuid, concurrent.futures
if '--isolated' not in sys.argv:
    raise SystemExit('请先在 18080 启动隔离服务，再指定 --isolated')
import requests,io,openpyxl
base='http://127.0.0.1:18080/api/'
def login(name):
 r=requests.post(base+'auth/login',json=dict(username=name,password='123456')).json()
 assert r['code']==200,r
 s=requests.Session()
 s.headers['Authorization']='Bearer '+r['data']['token']
 return s
a,m,n,t,w,s,b=map(login,['admin','suguan','suguan2','fudaoyuan','weixiu','stu20210101','stu20210102'])
def api(user,path,body=None,code=200,method=None):
 res=user.request(method or ('GET' if body is None else 'POST'),base+path,json=body).json()
 assert res['code']==code,(path,res)
 return res.get('data')
def sheet(user,path):
 resp=user.get(base+'students/excel/'+path)
 assert resp.content.startswith(b'PK'),resp.text[:120]
 return openpyxl.load_workbook(io.BytesIO(resp.content))

def keys(user):
    return {i['key']: i['read'] for i in api(user,'messages')}

def put(user,path,data,code=200):
    return api(user,path,data,code,'PUT')

def export(user,query=''):
    return list(sheet(user,'export'+query).active.values)[1:]

def upload(rows, success=True):
    book=sheet(a,'template')
    assert list(book.active.values)[0]==('学号','姓名','性别','班级')
    for row in rows:
        book.active.append(row)
    data=io.BytesIO()
    book.save(data)
    result=a.post(base+'students/excel/import',files={'file':('data.xlsx',data.getvalue())}).json()
    assert (result['code']==200)==success,result
    return result

assert all(r['buildingId']==1 and len(r['beds'])==r['usedBeds'] for r in api(m,'rooms/all?buildingId=2'))
assert all('beds' not in r for r in api(s,'rooms/available') + api(t,'rooms/all'))
for user in (t,s,w):
    put(user,'stay/bed',{},403)
for user in (s,w):
    api(user,'students/excel/export',code=403)
for user in (t,s,m,w):
    api(user,'students/excel/template',code=403)
    api(user,'students/excel/import',{},403)
api(m,'students/excel/export?buildingId=2',code=403)
assert {row[4] for row in export(m)}=={'1号楼'}
assert {row[3] for row in export(t)}=={'计算机2101','计算机2102'}
assert not export(t,'?className=软件2101')
assert len(export(t,'?keyword=张三&className=计算机2101'))==1
assert export(a,'?studentNo=stu20210101')[0][6:8] in [('1','待核实'),('1','已确认')]
print('PASS room privacy, import/export access, scoped spreadsheets')

prefix='00'+uuid.uuid4().hex[:8]
row=[prefix,'测试甲','女','软件2101']
bad=upload([row,row],False)
assert '3' in bad['msg'] and not export(a,'?studentNo='+prefix),bad
assert '2' in upload([[prefix,'=1+1','女','软件2101']],False)['msg']
assert upload([row,[prefix+'b','测试乙','男','软件2101']])['data']==2
x=login(prefix)
y=login(prefix+'b')
ids=[api(user,'stay/my')['student']['studentId'] for user in (x,y)]
assert not export(t,'?studentNo='+prefix)
print('PASS XLSX rollback, formula rejection, leading zeros, automatic student accounts')

change=dict(roomId=1,studentId=1,oldBedNo=1,bedNo=2,targetStudentId=2)
put(n,'stay/bed',change,403)
put(m,'stay/bed',change)
assert api(s,'stay/my')['student']['bedNo']==2
assert api(b,'stay/my')['student']['bedNo']==1
put(m,'stay/bed',dict(roomId=1,studentId=1,oldBedNo=2,bedNo=1,targetStudentId=2))
assert api(s,'stay/my')['student']['bedConfirmed']==1
def claim(student):
    return m.post(base+'stay/checkin', json=dict(studentId=student,roomId=3,bedNo=4)).json()
with concurrent.futures.ThreadPoolExecutor(2) as pool:
    results=list(pool.map(claim,ids))
assert sum(r['code']==200 for r in results)==1,results
winner=ids[[r['code'] for r in results].index(200)]
assert '占用' in claim(next(i for i in ids if i!=winner))['msg']
put(m,'rooms/3',dict(roomNo='103',bedCount=3),500)
put(m,'stay/bed',dict(roomId=3,studentId=winner,oldBedNo=4,bedNo=3))
api(m,'stay/checkout',dict(studentId=winner))
assert all(not api(user,'stay/my')['student'].get('bedNo') for user in (x,y))
api(m,'stay/checkin',dict(studentId=ids[0],roomId=3,bedNo=4))
api(m,'stay/checkin',dict(studentId=ids[1],roomId=3))
assert api(y,'stay/my')['student']['bedNo']==1
print('PASS swap, verification, competing requests, resize, move, release, reuse, automatic placement')

api(x,'stay/apply',dict(type=1,targetRoomId=13,reason='QA'))
apply=api(x,'stay/my-applies')[0]['applyId']
assert 'audit:'+str(apply) in keys(a)
for user in (m,n):
    assert 'audit:'+str(apply) not in keys(user)
    put(user,'stay/applies/'+str(apply)+'/audit',dict(status=1),403)
put(a,'stay/applies/'+str(apply)+'/audit',dict(status=1))
student=api(x,'stay/my')['student']
assert student['roomId']==13 and student['bedNo']>0
key='stay:'+str(apply)+':1'
assert key in keys(x) and key not in keys(y)
api(y,'messages/read',[key],403)
api(x,'messages/read',[key])
assert keys(x)[key]
api(x,'messages/read',['notice:1'])
assert keys(x)['notice:1'] and not keys(y)['notice:1']
assert 'notice:2' not in keys(t) and 'notice:3' not in keys(s)
assert all(k.startswith('repair:') for k in keys(w))
assert 'repair:2:3' in keys(b) and 'repair:2:3' not in keys(s)
assert 'repair:5:0' not in keys(m)
print('PASS cross-building approval isolation, notices, repair messages and private read state')

role=next(row for row in api(a,'roles') if row['roleId']==2)
try:
    put(a,'roles/2',{**role,'perms':'health:list'})
    api(m,'messages',code=403)
    api(m,'students/excel/export',code=403)
    put(m,'stay/bed',change,403)
    assert all('beds' not in r for r in api(m,'rooms/all'))
finally:
    put(a,'roles/2',role)
print('PASS live permission revocation')
